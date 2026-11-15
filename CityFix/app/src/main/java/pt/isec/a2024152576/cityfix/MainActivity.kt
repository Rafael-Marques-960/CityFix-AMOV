package pt.isec.a2024152576.cityfix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pt.isec.a2024152576.cityfix.ui.CityFixRoot
import pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CityFixApp
        setContent {
            CityFixTheme {
                CityFixRoot(app)
            }
        }
    }
}