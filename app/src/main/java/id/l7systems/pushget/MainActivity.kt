package id.l7systems.pushget

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("pushget", Context.MODE_PRIVATE)
        setContent {
            PushGetTheme {
                Root(prefs)
            }
        }
    }
}
