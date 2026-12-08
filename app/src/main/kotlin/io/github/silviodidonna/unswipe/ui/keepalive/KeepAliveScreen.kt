package io.github.silviodidonna.unswipe.ui.keepalive

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.common.LargeBar
import io.github.silviodidonna.unswipe.ui.common.MaxContentWidth
import io.github.silviodidonna.unswipe.ui.common.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeepAliveScreen(onBack: () -> Unit) {
  val context = LocalContext.current
  val brand = remember { brandOf(Build.MANUFACTURER) }
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = { LargeBar(stringResource(R.string.keepalive_title), scrollBehavior, onBack = onBack) },
  ) { padding ->
    KeepAliveContent(
      brand = brand,
      onOpenBattery = context::openBatterySettings,
      onOpenBrandSettings = { context.openBrandSettings(brand) },
      contentPadding = padding,
    )
  }
}

@Composable
fun KeepAliveContent(
  brand: Brand,
  onOpenBattery: () -> Unit,
  onOpenBrandSettings: () -> Unit,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(),
) {
  Column(
    modifier.fillMaxSize().verticalScroll(rememberScrollState()).consumeWindowInsets(contentPadding).padding(contentPadding),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(Modifier.widthIn(max = MaxContentWidth).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
      Text(
        stringResource(R.string.keepalive_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
      )
      Step(R.string.keepalive_step_battery, stringResource(R.string.keepalive_battery_text), R.string.keepalive_battery_button, onOpenBattery)
      Step(R.string.keepalive_step_brand, stringResource(brand.instructions()), R.string.keepalive_brand_button, onOpenBrandSettings)
      Step(R.string.keepalive_step_recents, stringResource(R.string.keepalive_recents_text), null, {})
    }
  }
}

@Composable
private fun Step(@StringRes title: Int, text: String, @StringRes button: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
  SectionCard(stringResource(title), modifier) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(text, style = MaterialTheme.typography.bodyMedium)
      if (button != null) Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(button)) }
    }
  }
}

@StringRes
private fun Brand.instructions() = when (this) {
  Brand.Huawei -> R.string.keepalive_brand_huawei
  Brand.Xiaomi -> R.string.keepalive_brand_xiaomi
  Brand.Oppo -> R.string.keepalive_brand_oppo
  Brand.Samsung -> R.string.keepalive_brand_samsung
  Brand.Vivo -> R.string.keepalive_brand_vivo
  Brand.Other -> R.string.keepalive_brand_other
}
