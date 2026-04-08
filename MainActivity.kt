package com.example.simplechat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class MainActivity : ComponentActivity() {

    private val client = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ChatScreen()
        }
    }

    @Composable
    fun ChatScreen() {
        var inputText by remember { mutableStateOf("") }
        val messages = remember { mutableStateListOf<Pair<String, String>>() }
        val scope = rememberCoroutineScope()

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(messages) { msg ->
                    Text(
                        text = "${msg.first}: ${msg.second}",
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }

            Row {
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f)
                )

                Button(onClick = {
                    val userMessage = inputText
                    messages.add("You" to userMessage)
                    inputText = ""

                    scope.launch {
                        val reply = sendMessage(userMessage)
                        messages.add("AI" to reply)
                    }
                }) {
                    Text("Send")
                }
            }
        }
    }

    private suspend fun sendMessage(message: String): String = withContext(Dispatchers.IO) {
        // TODO: Move API key to BuildConfig or secure storage
        val apiKey = System.getenv("OPENAI_API_KEY") ?: "YOUR_API_KEY_HERE"

        val json = JSONObject()
        json.put("model", "gpt-4o-mini")

        val messagesArray = JSONArray()
        val userObj = JSONObject()
        userObj.put("role", "user")
        userObj.put("content", message)
        messagesArray.put(userObj)

        json.put("messages", messagesArray)

        val body = RequestBody.create(
            MediaType.get("application/json"),
            json.toString()
        )

        val request = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(body)
            .build()

        return@withContext try {
            val response = client.newCall(request).execute()
            
            if (!response.isSuccessful) {
                "Error: ${response.code} ${response.message}"
            } else {
                val responseBody = response.body()?.string()
                    ?: return@withContext "Error: Empty response from server"

                val jsonResponse = JSONObject(responseBody)
                jsonResponse
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
            }

        } catch (e: IOException) {
            "Network Error: ${e.message}"
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }
}