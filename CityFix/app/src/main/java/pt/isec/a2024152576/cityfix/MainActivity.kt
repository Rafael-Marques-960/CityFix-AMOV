package pt.isec.a2024152576.cityfix

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.MutableStateFlow
import pt.isec.a2024152576.cityfix.ui.CityFixRoot
import pt.isec.a2024152576.cityfix.ui.theme.CityFixTheme

class MainActivity : ComponentActivity() {
    private val openImpactForm = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CityFixApp
        openImpactForm.value = intent.getBooleanExtra("openImpactForm", false)
        setContent {
            val open by openImpactForm.collectAsState()
            CityFixTheme {
                CityFixRoot(
                    app = app,
                    openImpactForm = open,
                    onImpactFormOpened = { openImpactForm.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openImpactForm.value = intent.getBooleanExtra("openImpactForm", false)
    }
}
