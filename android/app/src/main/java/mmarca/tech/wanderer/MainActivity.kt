package mmarca.tech.wanderer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import mmarca.tech.wanderer.core.design.WandererTheme
import mmarca.tech.wanderer.navigation.WandererRoot

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WandererTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    WandererRoot(container)
                }
            }
        }
    }
}
