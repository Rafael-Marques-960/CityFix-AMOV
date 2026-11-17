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
    private val openIncidentId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CityFixApp
        if (intent.getBooleanExtra("openImpactForm", false)) {
            intent.removeExtra("openImpactForm")
            openImpactForm.value = true
        }
        if (savedInstanceState == null) {
            openIncidentId.value = incidentIdOf(intent)
            intent.removeExtra("incidentId")
        }
        setContent {
            val open by openImpactForm.collectAsState()
            val incidentId by openIncidentId.collectAsState()
            CityFixTheme {
                CityFixRoot(
                    app = app,
                    openImpactForm = open,
                    onImpactFormOpened = {
                        intent.removeExtra("openImpactForm")
                        openImpactForm.value = false
                    },
                    openIncidentId = incidentId,
                    onIncidentOpened = {
                        intent.removeExtra("incidentId")
                        openIncidentId.value = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("openImpactForm", false)) {
            intent.removeExtra("openImpactForm")
            openImpactForm.value = true
        }
        incidentIdOf(intent)?.let {
            intent.removeExtra("incidentId")
            openIncidentId.value = it
        }
    }

    private fun incidentIdOf(intent: Intent): Long? {
        val id = intent.getLongExtra("incidentId", -1L)
        return if (id >= 0) id else null
    }
}
