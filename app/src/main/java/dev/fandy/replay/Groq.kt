package dev.fandy.replay

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Advice(val oppCards: List<String>, val oppElixir: Double?, val card: String, val x: Float, val y: Float, val why: String, val conf: Double)

object Groq {
    private const val PROMPT =
        "Ты тренер по Clash Royale. Кадр взят из повтора боя. Нижняя половина арены принадлежит игроку, верхняя сопернику. " +
        "Определи, какие карты соперника видны на арене, оцени его эликсир и предложи лучший ход игрока: карту и точку на арене. " +
        "Ответь ТОЛЬКО одним JSON без текста вокруг: " +
        "{\"opp_cards\":[\"названия\"],\"opp_elixir\":число от 0 до 10,\"best\":{\"card\":\"название\",\"x\":0.0,\"y\":0.0,\"why\":\"до 12 слов\"},\"conf\":0.0}. " +
        "x и y — доли ширины и высоты кадра. Не уверен — conf меньше 0.5 и card пустая строка. Не выдумывай карты. Уже известные карты соперника: "

    fun ask(key: String, model: String, jpegB64: String, known: Collection<String>): Advice {
        val content = JSONArray()
            .put(JSONObject().put("type", "text").put("text", PROMPT + known.joinToString(", ").ifEmpty { "нет" }))
            .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$jpegB64")))
        val body = JSONObject().put("model", model).put("temperature", 0.2).put("max_tokens", 500)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))
        val c = URL("https://api.groq.com/openai/v1/chat/completions").openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.connectTimeout = 4000; c.readTimeout = 12000; c.doOutput = true
        c.setRequestProperty("Authorization", "Bearer $key"); c.setRequestProperty("Content-Type", "application/json")
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = c.responseCode
        val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
        if (code !in 200..299) throw RuntimeException("Groq HTTP $code")
        var out = JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        out = out.replace(Regex("(?s)<think>.*?</think>"), "")
        val j = JSONObject(out.substring(out.indexOf('{'), out.lastIndexOf('}') + 1))
        val b = j.optJSONObject("best") ?: JSONObject()
        val cards = j.optJSONArray("opp_cards")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty()
        return Advice(
            cards, if (j.has("opp_elixir")) j.optDouble("opp_elixir") else null,
            b.optString("card"), b.optDouble("x", -1.0).toFloat(), b.optDouble("y", -1.0).toFloat(),
            b.optString("why"), j.optDouble("conf", 0.0)
        )
    }
}
