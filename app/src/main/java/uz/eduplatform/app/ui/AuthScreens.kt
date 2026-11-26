package uz.eduplatform.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.eduplatform.app.AppViewModel

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true,
        leadingIcon = { Icon(Icons.Default.Lock, null) },
        trailingIcon = {
            TextButton(onClick = { show = !show }) {
                Text(if (show) tr("Yashir", "Скрыть") else tr("Ko'rsat", "Показать"), color = Purple)
            }
        },
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        shape = RoundedCornerShape(14.dp), colors = fieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun LoginScreen(vm: AppViewModel, onSuccess: () -> Unit, onRegister: () -> Unit) {
    var login by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lang by vm.lang.collectAsState()

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
            LangSwitch(lang) { vm.setLang(it) }
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LogoBadge(84.dp)
            Spacer(Modifier.height(16.dp))
            Text(tr("Tizimga kirish", "Вход в систему"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text(tr("O'zingizning akkauntingizga kiring", "Войдите в свой аккаунт"),
                color = TextGrey, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(login, { login = it },
                label = { Text(tr("Elektron pochta yoki telefon", "Email или телефон")) },
                singleLine = true, leadingIcon = { Icon(Icons.Default.Email, null) },
                shape = RoundedCornerShape(14.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            PasswordField(pass, { pass = it }, tr("Parol", "Пароль"))
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = ErrorRed, fontSize = 14.sp)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(if (loading) tr("Kutilmoqda...", "Подождите...") else tr("Kirish", "Войти"), enabled = !loading) {
                loading = true
                scope.launch {
                    error = vm.login(login, pass)
                    loading = false
                    if (error == null) onSuccess()
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Hisobingiz yo'qmi? ", "Нет аккаунта? "), color = TextGrey, fontSize = 14.sp)
                Text(tr("Ro'yxatdan o'tish", "Регистрация"), color = Purple, fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp, modifier = Modifier.clickable(onClick = onRegister))
            }
        }
    }
}

@Composable
fun RegisterScreen(vm: AppViewModel, onSuccess: () -> Unit, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lang by vm.lang.collectAsState()

    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("Ortga", "Назад"), tint = Purple)
            }
            Spacer(Modifier.weight(1f))
            LangSwitch(lang) { vm.setLang(it) }
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LogoBadge(72.dp)
            Spacer(Modifier.height(12.dp))
            Text(tr("Ro'yxatdan o'tish", "Регистрация"), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text(tr("Yangi akkaunt yarating", "Создайте новый аккаунт"), color = TextGrey)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(name, { name = it }, label = { Text(tr("Ism", "Имя")) }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Person, null) },
                shape = RoundedCornerShape(14.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(login, { login = it },
                label = { Text(tr("Email yoki telefon (+998...)", "Email или телефон (+998...)")) },
                singleLine = true, leadingIcon = { Icon(Icons.Default.Email, null) },
                shape = RoundedCornerShape(14.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            PasswordField(pass, { pass = it }, tr("Parol (kamida 6 belgi)", "Пароль (минимум 6 символов)"))
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = ErrorRed, fontSize = 14.sp)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                if (loading) tr("Kutilmoqda...", "Подождите...") else tr("Ro'yxatdan o'tish", "Зарегистрироваться"),
                enabled = !loading
            ) {
                loading = true
                scope.launch {
                    error = vm.register(name, login, pass)
                    loading = false
                    if (error == null) onSuccess()
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
