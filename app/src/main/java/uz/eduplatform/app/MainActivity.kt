package uz.eduplatform.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import uz.eduplatform.app.ui.EduApp
import uz.eduplatform.app.ui.EduTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EduTheme { EduApp() } }
    }
}
