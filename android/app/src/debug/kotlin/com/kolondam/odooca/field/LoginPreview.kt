package com.kolondam.odooca.field

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kolondam.odooca.field.designsystem.OdoocaColors as C
import com.kolondam.odooca.field.designsystem.OdoocaTheme

internal enum class LoginSample(val identifier: String) {
    A("demo@example.invalid"),
    B("contoh.petugas.cabang.timur@example.invalid")
}

private val loginShape = RoundedCornerShape(14.dp)

@Composable
private fun LoginBrand() {
    val enlarged = LocalDensity.current.fontScale > 1.1f
    Column(Modifier.width(if (enlarged) 340.dp else 245.dp).heightIn(min = 90.dp)
        .testTag("brand").background(C.Nav, loginShape).padding(if (enlarged) 12.dp else 24.dp, 16.dp),
        Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("mikroo", color = C.Surface, style = style(32, 39, 700))
            Text("mobile app", Modifier.align(Alignment.CenterVertically)
                .background(Color(0xFF7A3F6B), RoundedCornerShape(6.dp)).padding(8.dp, 2.dp),
                color = C.Surface, style = style(12, 15, 700))
        }
        Text("Ciamik ERP by Odoo", color = Color(0xFFA3F4FF), style = style(14, 17, 600))
    }
}

@Composable
private fun LoginField(tag: String, label: String, value: String, hint: Boolean) {
    Column(Modifier.fillMaxWidth().testTag(tag)) {
        Text(label, color = C.Ink, style = style(13, 18, 600))
        Spacer(Modifier.height(6.dp))
        val shape = RoundedCornerShape(10.dp)
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag + "Box")
            .background(C.Surface, shape).border(1.dp, C.Border, shape).padding(14.dp, 8.dp),
            Alignment.CenterStart) {
            Text(value, color = if (hint) C.DisabledFg else C.Ink, style = style(15, 22, 400))
        }
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun LoginAction(secondary: Boolean) {
    Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(if (secondary) "sso" else "enter")
        .background(if (secondary) C.Surface else C.Primary, loginShape)
        .border(1.dp, if (secondary) C.Border else C.Primary, loginShape).padding(12.dp, 8.dp),
        Alignment.Center) {
        Text(if (secondary) "Masuk dengan SSO" else "Masuk", textAlign = TextAlign.Center,
            color = if (secondary) C.Primary else C.Surface, style = style(15, 22, 600))
    }
}

// The prototype links the entire body even on failure. Keep this illustration passive.
@Composable
internal fun LoginExample(failed: Boolean, sample: LoginSample) {
    val hint = !failed && sample == LoginSample.A
    Column(Modifier.fillMaxSize().testTag("body").background(C.Bg).verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp).padding(top = if (failed) 24.dp else 0.dp, bottom = 16.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().testTag("hero").heightIn(min = if (failed) 119.dp else 520.dp),
            Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            LoginBrand()
            Text("Masuk untuk memulai kerja", Modifier.testTag("tagline"), textAlign = TextAlign.Center,
                color = C.Mute, style = style(14, 17, 400))
        }
        if (failed) {
            Box(Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("error")
                .background(C.BadBg, RoundedCornerShape(12.dp)).padding(16.dp, 10.dp), Alignment.CenterStart) {
                Text("Pengguna atau kata sandi salah. Coba lagi.", color = C.Bad, style = style(13, 18, 600))
            }
        }
        LoginField("user", if (failed) "Pengguna" else "Masuk",
            if (hint) "Nama pengguna" else sample.identifier, hint)
        LoginField("mask", "Kata sandi", if (hint) "Kata sandi" else "••••••••", hint)
        LoginAction(false)
        if (failed) {
            Text("atau", Modifier.testTag("or"), color = C.Mute, style = style(13, 16, 400))
            LoginAction(true)
            Text("Lupa kata sandi? Hubungi admin cabang", Modifier.testTag("help"),
                color = C.Primary, style = style(14, 17, 600), textAlign = TextAlign.Center)
        } else {
            Text("Versi 1.0", Modifier.testTag("version"), color = C.Mute, style = style(13, 16, 400))
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun LoginStartPreview() = OdoocaTheme { LoginExample(false, LoginSample.A) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun LoginFailurePreview() = OdoocaTheme { LoginExample(true, LoginSample.A) }
