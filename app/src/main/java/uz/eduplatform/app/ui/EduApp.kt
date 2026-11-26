package uz.eduplatform.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import uz.eduplatform.app.AppViewModel

private val mainRoutes = listOf("home", "courses", "ai", "notebook", "profile")
private val longArg = { name: String -> navArgument(name) { type = NavType.LongType } }

@Composable
fun EduApp(vm: AppViewModel = viewModel()) {
    var splash by rememberSaveable { mutableStateOf(true) }
    val lang by vm.lang.collectAsState()
    LaunchedEffect(Unit) { delay(1300); splash = false }
    CompositionLocalProvider(LocalLang provides lang) {
        if (splash) SplashScreen() else MainContent(vm)
    }
}

@Composable
private fun MainContent(vm: AppViewModel) {
    val nav = rememberNavController()
    val start = remember { if (vm.userId.value >= 0) "home" else "login" }
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route

    fun goMain(r: String) = nav.navigate(r) {
        popUpTo("home") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = Purple, selectedTextColor = Purple,
        indicatorColor = Lavender, unselectedIconColor = TextGrey, unselectedTextColor = TextGrey
    )

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = {
            if (route in mainRoutes) NavigationBar(containerColor = Color.White) {
                NavigationBarItem(selected = route == "home", onClick = { goMain("home") },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text(tr("Bosh", "Главная"), maxLines = 1) }, colors = itemColors)
                NavigationBarItem(selected = route == "courses", onClick = { goMain("courses") },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, null) },
                    label = { Text(tr("Kurslar", "Курсы"), maxLines = 1) }, colors = itemColors)
                NavigationBarItem(selected = route == "ai", onClick = { goMain("ai") },
                    icon = { Icon(Icons.Default.Star, null) },
                    label = { Text(tr("AI ustoz", "ИИ"), maxLines = 1) }, colors = itemColors)
                NavigationBarItem(selected = route == "notebook", onClick = { goMain("notebook") },
                    icon = { Icon(Icons.Default.Create, null) },
                    label = { Text(tr("Daftar", "Тетрадь"), maxLines = 1) }, colors = itemColors)
                NavigationBarItem(selected = route == "profile", onClick = { goMain("profile") },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text(tr("Profil", "Профиль"), maxLines = 1) }, colors = itemColors)
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = start, modifier = Modifier.padding(pad)) {
            composable("login") {
                LoginScreen(vm,
                    onSuccess = { nav.navigate("home") { popUpTo("login") { inclusive = true } } },
                    onRegister = { nav.navigate("register") })
            }
            composable("register") {
                RegisterScreen(vm,
                    onSuccess = { nav.navigate("home") { popUpTo("login") { inclusive = true } } },
                    onBack = { nav.popBackStack() })
            }
            composable("home") {
                HomeScreen(vm,
                    onCourse = { nav.navigate("course/$it") },
                    onAllCourses = { goMain("courses") },
                    onProfile = { goMain("profile") })
            }
            composable("courses") {
                CoursesScreen(vm,
                    onCourse = { nav.navigate("course/$it") },
                    onLesson = { nav.navigate("lesson/$it") })
            }
            composable("ai") { AiScreen(vm) }
            composable("notebook") {
                NotebookScreen(vm, onOpen = { id, type -> nav.navigate("note/$id/$type") })
            }
            composable("tests") {
                TestsScreen(vm, onTest = { nav.navigate("test/$it") }, onBack = { nav.popBackStack() })
            }
            composable("course/{id}", listOf(longArg("id"))) {
                CourseDetailScreen(vm, it.arguments!!.getLong("id"),
                    onLesson = { id -> nav.navigate("lesson/$id") },
                    onTest = { id -> nav.navigate("test/$id") },
                    onBack = { nav.popBackStack() })
            }
            composable("lesson/{id}", listOf(longArg("id"))) {
                LessonScreen(vm, it.arguments!!.getLong("id"),
                    onBack = { nav.popBackStack() },
                    onAskAi = { goMain("ai") })
            }
            composable("test/{id}", listOf(longArg("id"))) {
                TestScreen(vm, it.arguments!!.getLong("id"),
                    onBack = { nav.popBackStack() },
                    onHome = { nav.popBackStack("home", false) })
            }
            composable("note/{id}/{type}", listOf(longArg("id"), navArgument("type") { type = NavType.StringType })) {
                NoteEditorScreen(vm, it.arguments!!.getLong("id"),
                    it.arguments!!.getString("type") ?: "text",
                    onBack = { nav.popBackStack() })
            }
            composable("profile") {
                ProfileScreen(vm,
                    onCourses = { goMain("courses") },
                    onTests = { nav.navigate("tests") },
                    onAdmin = { nav.navigate("admin") },
                    onLogout = {
                        vm.logout()
                        nav.navigate("login") { popUpTo(0) { inclusive = true } }
                    })
            }
            // ---- Admin panel ----
            composable("admin") {
                AdminHomeScreen(vm,
                    onCourses = { nav.navigate("admin/courses") },
                    onUsers = { nav.navigate("admin/users") },
                    onBack = { nav.popBackStack() })
            }
            composable("admin/courses") {
                AdminCoursesScreen(vm,
                    onEdit = { nav.navigate("admin/course/$it") },
                    onBack = { nav.popBackStack() })
            }
            composable("admin/course/{id}", listOf(longArg("id"))) {
                AdminCourseEditorScreen(vm, it.arguments!!.getLong("id"),
                    onBack = { nav.popBackStack() })
            }
            composable("admin/users") {
                AdminUsersScreen(vm, onBack = { nav.popBackStack() })
            }
        }
    }
}
