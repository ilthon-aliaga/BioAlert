package com.example.bioalert

import android.net.Uri
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.bioalert.ui.theme.BioAlertTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import com.google.firebase.firestore.FirebaseFirestore
import android.util.Log
import android.app.DatePickerDialog
import java.util.Calendar

val BioBlue = Color(0xFF30B4F5)
val LightBlueField = Color(0xFFEAF8FE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. INICIALIZACIÓN DE FIREBASE (Vital para que no crashee)
        FirebaseApp.initializeApp(this)

        enableEdgeToEdge()
        setContent {
            BioAlertTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "splash_screen") {
        composable("splash_screen") { SplashScreen(navController) }
        composable("welcome_screen") { WelcomeScreen(navController) }
        composable("register_screen") { RegisterScreen(navController) }
        composable("detailed_register_screen") { DetailedRegisterScreen(navController) }
        composable("login_real_screen") { LoginRealScreen(navController) }
    }
}

// --- PANTALLA SPLASH ---
@Composable
fun SplashScreen(navController: NavController) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(key1 = true) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = { OvershootInterpolator(2f).getInterpolation(it) })
        )
        delay(2000L)
        navController.navigate("welcome_screen") { popUpTo("splash_screen") { inclusive = true } }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(painter = painterResource(id = R.drawable.fondo), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Image(painter = painterResource(id = R.drawable.logo), contentDescription = null, modifier = Modifier.scale(scale.value).size(150.dp))
    }
}

// --- PANTALLA BIENVENIDA ---
@Composable
fun WelcomeScreen(navController: NavController) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Image(painter = painterResource(id = R.drawable.texto_logo), contentDescription = null, modifier = Modifier.fillMaxWidth(0.8f).height(100.dp), contentScale = ContentScale.Fit)

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
                Image(painter = painterResource(id = R.drawable.particulas), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Image(painter = painterResource(id = R.drawable.logo), contentDescription = null, modifier = Modifier.size(110.dp), contentScale = ContentScale.Fit)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { navController.navigate("login_real_screen") },
                    colors = ButtonDefaults.buttonColors(containerColor = BioBlue),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(text = "INICIAR SESIÓN", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "¿No tienes una cuenta?", color = Color.Black)
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { navController.navigate("register_screen") },
                    colors = ButtonDefaults.buttonColors(containerColor = BioBlue),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(text = "REGISTRATE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// --- PANTALLA REGISTRO (FIREBASE AUTH) ---
@Composable
fun RegisterScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance() // Instancia de Firebase

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            Image(painter = painterResource(id = R.drawable.texto_logo), contentDescription = null, modifier = Modifier.fillMaxWidth(0.5f).height(70.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                Image(painter = painterResource(id = R.drawable.particulas), contentDescription = null, modifier = Modifier.fillMaxSize().alpha(0.6f))
                Image(painter = painterResource(id = R.drawable.logo), contentDescription = null, modifier = Modifier.size(70.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))

            CustomField(value = email, onValueChange = { email = it }, label = "Email")
            Spacer(modifier = Modifier.height(12.dp))
            CustomField(value = password, onValueChange = { password = it }, label = "Contraseña", isPassword = true, isVisible = passwordVisible, onVisibilityChange = { passwordVisible = !passwordVisible })
            Spacer(modifier = Modifier.height(12.dp))
            CustomField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = "Confirmar contraseña", isPassword = true, isVisible = passwordVisible, onVisibilityChange = { passwordVisible = !passwordVisible })

            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { showTermsDialog = true }) {
                Checkbox(checked = termsAccepted, onCheckedChange = { showTermsDialog = true }, colors = CheckboxDefaults.colors(checkedColor = BioBlue))
                Text(text = "Acepto terminos y condiciones", fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (password == confirmPassword && email.isNotEmpty()) {
                        // CREAR USUARIO EN FIREBASE
                        auth.createUserWithEmailAndPassword(email.trim(), password)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    navController.navigate("detailed_register_screen")
                                } else {
                                    Toast.makeText(context, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                    } else {
                        Toast.makeText(context, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = termsAccepted,
                colors = ButtonDefaults.buttonColors(containerColor = if (termsAccepted) BioBlue else Color.LightGray),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("REGISTRATE", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (showTermsDialog) { TermsAndConditionsDialog(onAccept = { termsAccepted = true; showTermsDialog = false }, onDismiss = { showTermsDialog = false }) }
}

// --- PANTALLA LOGIN (FIREBASE AUTH) ---
@Composable
fun LoginRealScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            Image(painter = painterResource(id = R.drawable.texto_logo), contentDescription = null, modifier = Modifier.fillMaxWidth(0.5f).height(70.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                Image(painter = painterResource(id = R.drawable.particulas), contentDescription = null, modifier = Modifier.fillMaxSize().alpha(0.6f))
                Image(painter = painterResource(id = R.drawable.logo), contentDescription = null, modifier = Modifier.size(80.dp))
            }
            Spacer(modifier = Modifier.height(30.dp))

            CustomField(value = email, onValueChange = { email = it }, label = "Email")
            Spacer(modifier = Modifier.height(16.dp))
            CustomField(value = password, onValueChange = { password = it }, label = "Contraseña", isPassword = true, isVisible = passwordVisible, onVisibilityChange = { passwordVisible = !passwordVisible })

            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { showTermsDialog = true }) {
                Checkbox(checked = termsAccepted, onCheckedChange = { showTermsDialog = true }, colors = CheckboxDefaults.colors(checkedColor = BioBlue))
                Text(text = "Acepto terminos y condiciones", fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = {
                    if (email.isNotEmpty() && password.isNotEmpty()) {
                        // INICIAR SESIÓN EN FIREBASE
                        auth.signInWithEmailAndPassword(email.trim(), password)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    Toast.makeText(context, "Bienvenido", Toast.LENGTH_SHORT).show()
                                    // Aquí navegarías a tu pantalla principal (Home)
                                } else {
                                    Toast.makeText(context, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                    }
                },
                enabled = termsAccepted,
                colors = ButtonDefaults.buttonColors(containerColor = if (termsAccepted) BioBlue else Color(0xFFB0BEC5)),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("INICIAR SESIÓN", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (showTermsDialog) { TermsAndConditionsDialog(onAccept = { termsAccepted = true; showTermsDialog = false }, onDismiss = { showTermsDialog = false }) }
}

// --- PANTALLA DETALLES ---
@Composable
fun DetailedRegisterScreen(navController: NavController) {
    var nombres by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var fechaNacimiento by remember { mutableStateOf("") } // Aquí se guardará la fecha elegida
    var direccion by remember { mutableStateOf("") }
    var celular by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? -> selectedImageUri = uri }

    // --- LÓGICA DEL CALENDARIO ---
    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            // Formateamos la fecha seleccionada (mes + 1 porque empieza en 0)
            fechaNacimiento = "$dayOfMonth/${month + 1}/$year"
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- Encabezado ---
            Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { }) { Icon(Icons.Default.Menu, contentDescription = "Menú", modifier = Modifier.size(30.dp)) }
                Spacer(modifier = Modifier.weight(1f))
                Image(painter = painterResource(id = R.drawable.texto_logo), contentDescription = null, modifier = Modifier.height(55.dp).fillMaxWidth(0.6f), contentScale = ContentScale.Fit)
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- Campos de Texto ---
            CustomField(value = nombres, onValueChange = { nombres = it }, label = "Nombres completos")
            Spacer(modifier = Modifier.height(12.dp))
            CustomField(value = apellidos, onValueChange = { apellidos = it }, label = "Apellidos completos")
            Spacer(modifier = Modifier.height(12.dp))
            CustomField(value = dni, onValueChange = { dni = it }, label = "DNI")

            Spacer(modifier = Modifier.height(12.dp))

            // --- CAMPO DE FECHA CON CALENDARIO ---
            Box(modifier = Modifier.fillMaxWidth().clickable { datePickerDialog.show() }) {
                OutlinedTextField(
                    value = fechaNacimiento,
                    onValueChange = { }, // Bloqueamos la escritura manual
                    label = { Text("Fecha de Nacimiento") },
                    readOnly = true, // Evita que se abra el teclado
                    enabled = false, // Permite el click pero no la edición directa
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = BioBlue) },
                    colors = TextFieldDefaults.colors(
                        disabledContainerColor = LightBlueField,
                        disabledLabelColor = Color.Black,
                        disabledTextColor = Color.Black,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            CustomField(value = direccion, onValueChange = { direccion = it }, label = "Dirección")
            Spacer(modifier = Modifier.height(12.dp))
            CustomField(value = celular, onValueChange = { celular = it }, label = "Celular")

            // ... (Resto del código de multimedia, checkbox y botón confirmar se mantiene igual)
            Spacer(modifier = Modifier.height(20.dp))
            Box(modifier = Modifier.fillMaxWidth().height(110.dp).background(color = LightBlueField, shape = RoundedCornerShape(12.dp)).clickable { launcher.launch("image/*") }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (selectedImageUri == null) {
                        Text("Subir archivos multimedia", color = BioBlue, fontSize = 15.sp)
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(40.dp))
                        Text("¡Archivo seleccionado!", color = Color(0xFF4CAF50))
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = true, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = BioBlue))
                Text("Acepto terminos y condiciones", fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    val userId = auth.currentUser?.uid
                    if (userId != null) {
                        val userProfile = hashMapOf(
                            "nombres" to nombres,
                            "apellidos" to apellidos,
                            "dni" to dni,
                            "fechaNacimiento" to fechaNacimiento,
                            "direccion" to direccion,
                            "celular" to celular
                        )
                        db.collection("Pacientes").document(userId).set(userProfile)
                            .addOnSuccessListener { Toast.makeText(context, "¡Datos guardados con éxito!", Toast.LENGTH_SHORT).show() }
                            .addOnFailureListener { e -> Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show() }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BioBlue),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("CONFIRMAR", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// --- COMPONENTES AUXILIARES ---
@Composable
fun CustomField(value: String, onValueChange: (String) -> Unit, label: String, isPassword: Boolean = false, isVisible: Boolean = false, onVisibilityChange: () -> Unit = {}) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = true,
        visualTransformation = if (isPassword && !isVisible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = { if (isPassword) { IconButton(onClick = onVisibilityChange) { Icon(if (isVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, null) } } },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(focusedContainerColor = LightBlueField, unfocusedContainerColor = LightBlueField, focusedIndicatorColor = BioBlue, unfocusedIndicatorColor = Color.Transparent)
    )
}

@Composable
fun BottomNavigationBar(navController: NavController? = null) {
    BottomAppBar(containerColor = Color(0xFFBCE3F7), modifier = Modifier.height(60.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            IconButton(onClick = { navController?.navigate("welcome_screen") }) { Icon(Icons.Default.Home, null) }
            IconButton(onClick = { }) { Icon(Icons.Default.Search, null, Modifier.size(32.dp)) }
            IconButton(onClick = { }) { Icon(Icons.Default.Person, null) }
        }
    }
}

@Composable
fun TermsAndConditionsDialog(onAccept: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Términos y Condiciones", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(text = "El uso de la aplicación móvil de apoyo clínico para la inferencia del riesgo de neumonía mediante técnicas de Machine Learning Multimodal implica la aceptación plena de los presentes Términos y Condiciones. Esta aplicación ha sido desarrollada con fines exclusivamente académicos y de investigación universitaria, por lo que su uso está orientado al apoyo informativo y educativo, y no reemplaza bajo ninguna circunstancia la evaluación, diagnóstico, tratamiento ni la opinión de un profesional de la salud calificado. Los resultados generados por la aplicación representan únicamente estimaciones basadas en modelos computacionales y pueden estar sujetos a márgenes de error.\n" +
                        "\n" +
                        "\n" +
                        "El usuario reconoce y acepta que la información ingresada en la aplicación, como datos clínicos, síntomas u otros registros, será utilizada únicamente para el funcionamiento del sistema y para fines académicos del proyecto, garantizando la confidencialidad y el tratamiento responsable de los datos conforme a la Ley N.º 29733, Ley de Protección de Datos Personales del Perú. La aplicación no comparte información personal con terceros y adopta medidas razonables para proteger la seguridad de los datos, sin embargo, no se garantiza una protección absoluta frente a accesos no autorizados.\n" +
                        "\n" +
                        "\n" +
                        "Los desarrolladores no asumen responsabilidad alguna por decisiones médicas, clínicas o personales tomadas por el usuario basándose en los resultados proporcionados por la aplicación. El usuario es responsable del uso que haga de la información obtenida y se compromete a no utilizar la aplicación con fines ilegales, indebidos o contrarios a la ética. Asimismo, los desarrolladores se reservan el derecho de modificar, actualizar o suspender la aplicación en cualquier momento sin previo aviso, como parte del desarrollo y mejora continua del proyecto académico.", textAlign = androidx.compose.ui.text.style.TextAlign.Justify)
            }
        },
        confirmButton = { Button(onClick = onAccept, colors = ButtonDefaults.buttonColors(containerColor = BioBlue)) { Text("Aceptar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = Color.Gray) } },
        shape = RoundedCornerShape(12.dp), containerColor = Color.White
    )
}