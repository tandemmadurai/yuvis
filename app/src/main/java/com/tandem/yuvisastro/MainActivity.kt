package com.tandem.yuvisastro

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.AnnotatedString
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.tandem.yuvisastro.ui.theme.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Hide System Bars (Status Bar & Navigation Bar) for a full-screen experience
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            YuvisAstroTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = BackgroundParchment) {
                    RasiChartApp()
                }
            }
        }
    }
}

val PlanetBlue = Color(0xFFB3E5FC)
val DarkWhite = Color(0xFFF5F5F5)

val planetShortNames = mapOf(
    "சூரியன்" to "சூ",
    "சந்திரன்" to "ச",
    "செவ்வாய்" to "செ",
    "புதன்" to "பு",
    "குரு" to "கு",
    "சுக்கிரன்" to "சு",
    "சனி" to "ச",
    "ராகு" to "ரா",
    "கேது" to "கே",
    "லக்கினம்" to "ல"
)

val tamilRasis = listOf(
    "மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்", 
    "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்", 
    "தனுசு", "மகரம்", "கும்பம்", "மீனம்"
)

val tamilNakshatras = listOf(
    "அஸ்வினி", "பரணி", "கார்த்திகை", "ரோகிணி", "மிருகசீரிஷம்", 
    "திருவாதிரை", "புனர்பூசம்", "பூசம்", "ஆயில்யம்", "மகம்", 
    "பூரம்", "உத்திரம்", "அஸ்தம்", "சித்திரை", "சுவாதி", 
    "விசாகம்", "அனுஷம்", "கேட்டை", "மூலம்", "பூராடம்", 
    "உத்திராடம்", "திருவோணம்", "அவிட்டம்", "சதயம்", 
    "பூரட்டாதி", "உத்திரட்டாதி", "ரேவதி"
)

fun validateDob(digits: String): String? {
    if (digits.isEmpty()) return null
    
    val day = digits.substring(0, minOf(digits.length, 2)).toIntOrNull() ?: 0
    if (digits.length >= 1 && day > 31) return "Day must be 01-31"
    if (digits.length >= 2 && day == 0) return "Day cannot be 00"

    if (digits.length >= 4) {
        val month = digits.substring(2, 4).toIntOrNull() ?: 0
        if (month !in 1..12) return "Month must be 01-12"
    }

    if (digits.length < 8) return null
    
    val dayFull = digits.substring(0, 2).toInt()
    val monthFull = digits.substring(2, 4).toInt()
    val yearFull = digits.substring(4, 8).toInt()

    return try {
        val date = LocalDate.of(yearFull, monthFull, dayFull)
        if (date.isAfter(LocalDate.now())) {
            "Future date not allowed"
        } else {
            null
        }
    } catch (e: Exception) {
        "Invalid calendar date"
    }
}

fun validateTob(digits: String): String? {
    if (digits.isEmpty()) return null
    
    val hour = digits.substring(0, minOf(digits.length, 2)).toIntOrNull() ?: 0
    if (digits.length >= 1 && hour > 12) return "Hour must be 01-12 (AM/PM)"
    if (digits.length >= 2 && hour == 0) return "Hour must be 01-12"

    if (digits.length >= 4) {
        val min = digits.substring(2, 4).toIntOrNull() ?: 0
        if (min !in 0..59) return "Minute must be 00-59"
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RasiChartApp() {
    val context = LocalContext.current
    val chartData = remember { mutableStateMapOf<Int, List<String>>() }
    var selectedPlanet by remember { mutableStateOf<String?>(null) }
    var clientName by remember { mutableStateOf("") }
    var showDetailsScreen by remember { mutableStateOf(false) }

    // Astrology Details State
    var star by remember { mutableStateOf("") }
    var rasi by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var tob by remember { mutableStateOf("") }
    var tobAmPm by remember { mutableStateOf("AM") }
    var pob by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var lagnam by remember { mutableStateOf("") }
    var dasaPlanet by remember { mutableStateOf("") }
    var dasaYears by remember { mutableStateOf("") }
    var dasaMonths by remember { mutableStateOf("") }
    var dasaDays by remember { mutableStateOf("") }
    var isReadOnly by remember { mutableStateOf(false) }

    // Validation Errors
    var dobError by remember { mutableStateOf<String?>(null) }
    var tobError by remember { mutableStateOf<String?>(null) }

    // Planet-specific Rasis and Stars
    val planetRasis = remember { mutableStateMapOf<String, String>() }
    val planetStars = remember { mutableStateMapOf<String, String>() }

    // Search Autocomplete State
    var isSearchExpanded by remember { mutableStateOf(false) }
    var fileList by remember { mutableStateOf(context.fileList().filter { it.endsWith(".json") }.map { it.removeSuffix(".json").replace("_", " ") }) }

    fun loadChartIntoState(chart: ClientChart) {
        clientName = chart.clientName
        star = chart.star
        rasi = chart.rasi
        dob = chart.dob.filter { it.isDigit() }
        
        val tobParts = chart.tob.split(" ")
        tob = (tobParts.getOrNull(0) ?: "").filter { it.isDigit() }
        tobAmPm = tobParts.getOrNull(1) ?: "AM"
        
        pob = chart.pob
        longitude = chart.longitude
        latitude = chart.latitude
        lagnam = chart.lagnam
        
        if (chart.dasaPlanet.isNotEmpty()) {
            dasaPlanet = chart.dasaPlanet
            dasaYears = chart.dasaYears
            dasaMonths = chart.dasaMonths
            dasaDays = chart.dasaDays
        } else if (chart.dasaBalance.isNotEmpty()) {
            // Basic migration: "ராகு 10 வருடம், 4 மாதம், 19 தேதி" or "ரா 10 வருடம்..."
            val planets = listOf("சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு", "சுக்கிரன்", "சனி", "ராகு", "கேது")
            val shortPlanets = planets.map { planetShortNames[it] ?: it }
            
            // Try to find a short name match first as it's more specific now
            dasaPlanet = shortPlanets.firstOrNull { chart.dasaBalance.startsWith(it) } 
                ?: planets.firstOrNull { chart.dasaBalance.contains(it) }?.let { planetShortNames[it] }
                ?: ""
            
            val numbers = chart.dasaBalance.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }
            dasaYears = numbers.getOrNull(0) ?: ""
            dasaMonths = numbers.getOrNull(1) ?: ""
            dasaDays = numbers.getOrNull(2) ?: ""
        } else {
            dasaPlanet = ""
            dasaYears = ""
            dasaMonths = ""
            dasaDays = ""
        }

        chartData.clear()
        for (i in 1..12) chartData[i] = emptyList()
        chart.houses.forEach { (k, v) -> chartData[k] = v }
        
        planetRasis.clear()
        if (chart.planetRasis.isNotEmpty()) {
            planetRasis.putAll(chart.planetRasis)
        } else {
            // Migration: fill planetRasis from houses map
            chart.houses.forEach { (houseNum, planetsInHouse) ->
                val rasiName = tamilRasis.getOrNull(houseNum - 1) ?: ""
                planetsInHouse.forEach { symbol ->
                    val fullName = planetShortNames.entries.firstOrNull { it.value == symbol }?.key
                    if (fullName != null) planetRasis[fullName] = rasiName
                }
            }
        }

        planetStars.clear()
        planetStars.putAll(chart.planetStars)
        
        dobError = null
        tobError = null
        isReadOnly = true
    }

    // Initialize 1..12 houses
    LaunchedEffect(Unit) {
        if (chartData.isEmpty()) {
            for (i in 1..12) chartData[i] = emptyList()
        }
    }

    val onSaveChart = {
        if (clientName.isBlank()) {
            Toast.makeText(context, "பெயரை உள்ளிடவும்", Toast.LENGTH_SHORT).show()
        } else if (dobError != null || tobError != null) {
            Toast.makeText(context, "Please fix errors in Date/Time", Toast.LENGTH_SHORT).show()
        } else if (dob.length < 8 || tob.length < 4) {
            Toast.makeText(context, "Complete Date/Time info required", Toast.LENGTH_SHORT).show()
        } else {
            val fDob = buildString {
                for (i in dob.indices) {
                    append(dob[i])
                    if (i == 1 || i == 3) append(":")
                }
            }
            val fTob = buildString {
                for (i in tob.indices) {
                    append(tob[i])
                    if (i == 1) append(":")
                }
            }
            val formattedDasa = if (dasaPlanet.isNotEmpty()) "$dasaPlanet $dasaYears வருடம், $dasaMonths மாதம், $dasaDays தேதி" else ""
            saveChart(context, clientName, chartData.toMap(), star, rasi, fDob, "$fTob $tobAmPm", pob, "ராசி", longitude, latitude, formattedDasa, dasaPlanet, dasaYears, dasaMonths, dasaDays, lagnam, planetRasis.toMap(), planetStars.toMap())
            fileList = context.fileList().filter { it.endsWith(".json") }.map { it.removeSuffix(".json").replace("_", " ") }
            isReadOnly = true
        }
    }

    if (showDetailsScreen) {
        DetailsScreen(
            name = clientName,
            onNameChange = { clientName = it },
            star = star,
            onStarChange = { star = it },
            rasi = rasi,
            onRasiChange = { rasi = it },
            dob = dob,
            onDobChange = { 
                val d = it.filter { c -> c.isDigit() }.take(8)
                dob = d
                dobError = validateDob(d)
            },
            dobError = dobError,
            tob = tob,
            onTobChange = { 
                val t = it.filter { c -> c.isDigit() }.take(4)
                tob = t
                tobError = validateTob(t)
            },
            tobError = tobError,
            tobAmPm = tobAmPm,
            onTobAmPmChange = { tobAmPm = it },
            pob = pob,
            onPobChange = { pob = it },
            long = longitude,
            onLongChange = { longitude = it },
            lat = latitude,
            onLatChange = { latitude = it },
            lagnam = lagnam,
            onLagnamChange = { lagnam = it },
            dasaPlanet = dasaPlanet,
            onDasaPlanetChange = { dasaPlanet = it },
            dasaYears = dasaYears,
            onDasaYearsChange = { dasaYears = it },
            dasaMonths = dasaMonths,
            onDasaMonthsChange = { dasaMonths = it },
            dasaDays = dasaDays,
            onDasaDaysChange = { dasaDays = it },
            planetRasis = planetRasis.toMap(),
            onPlanetRasiChange = { planetName, rasiName ->
                planetRasis[planetName] = rasiName
                // Sync with chart grid
                val houseNum = tamilRasis.indexOf(rasiName) + 1
                if (houseNum in 1..12) {
                    // Remove from all other houses
                    for (h in 1..12) {
                        chartData[h] = chartData[h]?.filter { it != planetName } ?: emptyList()
                    }
                    // Add to new house
                    chartData[houseNum] = (chartData[houseNum] ?: emptyList()) + planetName
                }
            },
            planetStars = planetStars.toMap(),
            onPlanetStarChange = { planet, starName ->
                planetStars[planet] = starName
            },
            isReadOnly = isReadOnly,
            onEditToggle = { isReadOnly = !isReadOnly },
            onDismiss = { showDetailsScreen = false },
            onSave = { showDetailsScreen = false }
        )
    } else {
        MainChartScreen(
            clientName = clientName,
            onClientNameChange = { clientName = it },
            chartData = chartData,
            selectedPlanet = selectedPlanet,
            onPlanetSelect = { selectedPlanet = it },
            onReset = { 
                chartData.clear()
                for (i in 1..12) chartData[i] = emptyList()
                clientName = ""
                star = ""; rasi = ""; dob = ""; tob = ""; tobAmPm = "AM"; pob = ""; longitude = ""; latitude = ""; lagnam = ""; dasaPlanet = ""; dasaYears = ""; dasaMonths = ""; dasaDays = ""
                planetRasis.clear()
                planetStars.clear()
                dobError = null
                tobError = null
                isReadOnly = false
            },
            onSave = onSaveChart,
            onPlanetRasiChange = { planetName, rasiName ->
                planetRasis[planetName] = rasiName
                val houseNum = tamilRasis.indexOf(rasiName) + 1
                // Remove from all houses
                for (h in 1..12) {
                    chartData[h] = chartData[h]?.filter { it != planetName } ?: emptyList()
                }
                // Add if rasi selected
                if (houseNum in 1..12) {
                    chartData[houseNum] = (chartData[houseNum] ?: emptyList()) + planetName
                }
            },
            isSearchExpanded = isSearchExpanded,
            onSearchExpandedChange = { isSearchExpanded = it },
            onNavigateToDetails = { showDetailsScreen = true },
            isReadOnly = isReadOnly,
            fileList = fileList,
            onLoadChart = { loadChartIntoState(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainChartScreen(
    clientName: String,
    onClientNameChange: (String) -> Unit,
    chartData: MutableMap<Int, List<String>>,
    selectedPlanet: String?,
    onPlanetSelect: (String?) -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onPlanetRasiChange: (String, String) -> Unit,
    isSearchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onNavigateToDetails: () -> Unit,
    isReadOnly: Boolean,
    fileList: List<String>,
    onLoadChart: (ClientChart) -> Unit
) {
    val context = LocalContext.current
    val filteredFiles = fileList.filter { it.contains(clientName, ignoreCase = true) }

    // Forced to Portrait for testing as per ref image
    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Title with icon
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onSearchExpandedChange(true) }) {
                            Text("🪐", fontSize = 20.sp)
                            Spacer(Modifier.width(4.dp))
                            Text("New client", fontSize = 22.sp, color = HeaderBrown, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.width(12.dp))

                        // Search Field
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DividerTan.copy(alpha = 0.4f))
                                .padding(horizontal = 4.dp)
                        ) {
                            Column {
                                TextField(
                                    value = clientName,
                                    onValueChange = {
                                        onClientNameChange(it)
                                        onSearchExpandedChange(true)
                                    },
                                    placeholder = { Text("Search client") },
                                    readOnly = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { if (it.isFocused) onSearchExpandedChange(true) }
                                        .clickable { onSearchExpandedChange(true) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Search, null, tint = HeaderBrown, modifier = Modifier.size(24.dp).clickable { onSearchExpandedChange(true) })
                                    },
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = 18.sp, color = HeaderBrown, fontWeight = FontWeight.Bold)
                                )

                                if (isSearchExpanded && (filteredFiles.isNotEmpty() || fileList.isNotEmpty())) {
                                    DropdownMenu(
                                        expanded = isSearchExpanded,
                                        onDismissRequest = { onSearchExpandedChange(false) },
                                        modifier = Modifier.fillMaxWidth(0.6f),
                                        properties = PopupProperties(focusable = false)
                                    ) {
                                        // Add New Client Option
                                        DropdownMenuItem(
                                            text = { 
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(18.dp)) // Using Delete as proxy for Plus if Add not available
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("➕ புதிய பெயர் (Add New Name)", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                                                }
                                            },
                                            onClick = {
                                                onNavigateToDetails()
                                                onSearchExpandedChange(false)
                                            }
                                        )
                                        
                                        Divider(color = DividerTan.copy(alpha = 0.5f))

                                        val displayList = if (clientName.isEmpty()) fileList else filteredFiles
                                        displayList.forEach { name ->
                                            DropdownMenuItem(
                                                text = { Text(name) },
                                                onClick = {
                                                    try {
                                                        val fileName = "${name.replace(" ", "_")}.json"
                                                        val jsonString = context.openFileInput(fileName).bufferedReader().use { it.readText() }
                                                        val chart = Json.decodeFromString<ClientChart>(jsonString)
                                                        onLoadChart(chart)
                                                        onSearchExpandedChange(false)
                                                    } catch (e: Exception) {
                                                        Toast.makeText(context, "Error", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "✨ தேர்ந்தெடுத்து வை (Tap Planet then House)",
                color = HeaderBrown,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(modifier = Modifier.weight(1f)) {
                // Sidebar
                Column(
                    modifier = Modifier
                        .weight(0.35f)
                        .fillMaxHeight()
                        .padding(end = 8.dp)
                ) {
                    if (clientName.isNotEmpty()) {
                        Text(
                            text = "👤 $clientName",
                            color = HeaderBrown,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Text("🌙 கோள்கள்", color = HeaderBrown, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        PlanetSidebar(
                            selectedPlanet = selectedPlanet,
                            onPlanetSelect = { onPlanetSelect(it) },
                            onShowDetails = {
                                if (clientName.isEmpty()) {
                                    Toast.makeText(context, "choose a client", Toast.LENGTH_SHORT).show()
                                } else {
                                    onNavigateToDetails()
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    ControlButtonsRow(
                        onReset = onReset,
                        onSave = onSave,
                        isEnabled = !isReadOnly
                    )
                }

                // Chart
                Column(modifier = Modifier.weight(0.65f)) {
                    RasiChartGrid(
                        chartData = chartData,
                        onHouseClick = { houseNum ->
                            if (!isReadOnly) {
                                val planet = selectedPlanet
                                if (planet != null) {
                                    handleHouseClick(houseNum, selectedPlanet, chartData) { onPlanetSelect(null) }
                                    if (planet != "லக்கினம்") {
                                        onPlanetRasiChange(planet, tamilRasis.getOrNull(houseNum - 1) ?: "")
                                    }
                                } else {
                                    // Clear house
                                    val removed = chartData[houseNum] ?: emptyList()
                                    handleHouseClick(houseNum, null, chartData) {}
                                    removed.forEach { if (it != "லக்கினம்") onPlanetRasiChange(it, "") }
                                }
                            } else {
                                Toast.makeText(context, "Retrieved data is Read-Only. Click Details -> Edit to modify.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    name: String, onNameChange: (String) -> Unit,
    star: String, onStarChange: (String) -> Unit,
    rasi: String, onRasiChange: (String) -> Unit,
    dob: String, onDobChange: (String) -> Unit,
    dobError: String?,
    tob: String, onTobChange: (String) -> Unit,
    tobError: String?,
    tobAmPm: String, onTobAmPmChange: (String) -> Unit,
    pob: String, onPobChange: (String) -> Unit,
    long: String, onLongChange: (String) -> Unit,
    lat: String, onLatChange: (String) -> Unit,
    lagnam: String, onLagnamChange: (String) -> Unit,
    dasaPlanet: String, onDasaPlanetChange: (String) -> Unit,
    dasaYears: String, onDasaYearsChange: (String) -> Unit,
    dasaMonths: String, onDasaMonthsChange: (String) -> Unit,
    dasaDays: String, onDasaDaysChange: (String) -> Unit,
    planetRasis: Map<String, String>,
    onPlanetRasiChange: (String, String) -> Unit,
    planetStars: Map<String, String>,
    onPlanetStarChange: (String, String) -> Unit,
    isReadOnly: Boolean,
    onEditToggle: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    var starExpanded by remember { mutableStateOf(false) }
    var rasiExpanded by remember { mutableStateOf(false) }
    var lagnamExpanded by remember { mutableStateOf(false) }
    var dasaPlanetExpanded by remember { mutableStateOf(false) }

    // Lock to Portrait
    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {}
    }

    BackHandler {
        onDismiss()
    }

    Surface(
        modifier = Modifier.fillMaxSize().imePadding(),
        color = BackgroundParchment
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Back Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = HeaderBrown),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("⬅️ பின் (Back)", color = Color.White, fontSize = 12.sp)
                }

                Spacer(Modifier.weight(1f))

                // Center: Add/Edit Button
                Button(
                    onClick = onEditToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReadOnly) AccentGold else Color(0xFF9E9E9E)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        if (isReadOnly) "✏️ திருத்து (Edit)" else "🔓 திருத்தலாம் (Editable)", 
                        color = Color.White, 
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.weight(1f))

                // Right: Add Chart Button
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("➕ சாதகம் சேர்க்க (Add Chart)", color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Scrollable Form Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. பெயர் (Name)
                OutlinedTextField(value = name, onValueChange = onNameChange, label = { Text("பெயர்") }, modifier = Modifier.fillMaxWidth(), readOnly = isReadOnly)

                // 2. பிறந்த தேதி (DOB)
                OutlinedTextField(
                    value = dob, 
                    onValueChange = onDobChange, 
                    label = { Text("பிறந்த தேதி") }, 
                    placeholder = { Text("01:01:1111") }, 
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isReadOnly,
                    isError = dobError != null,
                    supportingText = { dobError?.let { Text(it) } },
                    visualTransformation = DateTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                // 3. நேரம் (Time)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tob, 
                        onValueChange = onTobChange, 
                        label = { Text("நேரம்") }, 
                        placeholder = { Text("01:01") },
                        modifier = Modifier.weight(1f),
                        readOnly = isReadOnly,
                        isError = tobError != null,
                        supportingText = { tobError?.let { Text(it) } },
                        visualTransformation = TimeTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Button(
                            onClick = { if (!isReadOnly) onTobAmPmChange("AM") },
                            modifier = Modifier.height(36.dp).width(60.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (tobAmPm == "AM") HeaderBrown else DividerTan),
                            shape = RoundedCornerShape(4.dp)
                        ) { Text("AM", color = if (tobAmPm == "AM") Color.White else HeaderBrown) }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { if (!isReadOnly) onTobAmPmChange("PM") },
                            modifier = Modifier.height(36.dp).width(60.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (tobAmPm == "PM") HeaderBrown else DividerTan),
                            shape = RoundedCornerShape(4.dp)
                        ) { Text("PM", color = if (tobAmPm == "PM") Color.White else HeaderBrown) }
                    }
                }

                // 4. பிறந்த இடம் (Place of Birth)
                OutlinedTextField(value = pob, onValueChange = onPobChange, label = { Text("பிறந்த இடம்") }, modifier = Modifier.fillMaxWidth(), readOnly = isReadOnly)

                // 5. லக்கினம் (Lagnam)
                ExposedDropdownMenuBox(
                    expanded = if (isReadOnly) false else lagnamExpanded,
                    onExpandedChange = { if (!isReadOnly) lagnamExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = lagnam,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("லக்கினம்") },
                        trailingIcon = { if (!isReadOnly) ExposedDropdownMenuDefaults.TrailingIcon(expanded = lagnamExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = lagnamExpanded, onDismissRequest = { lagnamExpanded = false }) {
                        tamilRasis.forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { onLagnamChange(option); lagnamExpanded = false })
                        }
                    }
                }

                // 6. நட்சத்திரம் (Star)
                ExposedDropdownMenuBox(
                    expanded = if (isReadOnly) false else starExpanded,
                    onExpandedChange = { if (!isReadOnly) starExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = star,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("நட்சத்திரம்") },
                        trailingIcon = { if (!isReadOnly) ExposedDropdownMenuDefaults.TrailingIcon(expanded = starExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = starExpanded, onDismissRequest = { starExpanded = false }) {
                        tamilNakshatras.forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { onStarChange(option); starExpanded = false })
                        }
                    }
                }

                // 7. ராசி (Rasi)
                ExposedDropdownMenuBox(
                    expanded = if (isReadOnly) false else rasiExpanded,
                    onExpandedChange = { if (!isReadOnly) rasiExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = rasi,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ராசி") },
                        trailingIcon = { if (!isReadOnly) ExposedDropdownMenuDefaults.TrailingIcon(expanded = rasiExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = rasiExpanded, onDismissRequest = { rasiExpanded = false }) {
                        tamilRasis.forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { onRasiChange(option); rasiExpanded = false })
                        }
                    }
                }

                // 8. தீர்க்காம்சம் (Longitude)
                OutlinedTextField(
                    value = long, 
                    onValueChange = onLongChange, 
                    label = { Text("தீர்க்காம்சம் (e.g. -078.07)") }, 
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isReadOnly,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )

                // 9. அக்ஷாம்சம் (Latitude)
                OutlinedTextField(
                    value = lat, 
                    onValueChange = onLatChange, 
                    label = { Text("அக்ஷாம்சம் (e.g. +09.55)") }, 
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = isReadOnly,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )

                // 10. கோள்களின் நிலை (Planet Positions)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("கோள்களின் நிலை", color = HeaderBrown, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    listOf("சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு", "சுக்கிரன்", "சனி", "ராகு", "கேது").forEach { planet ->
                        PlanetPositionRow(
                            planet = planet,
                            selectedRasi = planetRasis[planet] ?: "",
                            onRasiChange = { onPlanetRasiChange(planet, it) },
                            selectedStar = planetStars[planet] ?: "",
                            onStarChange = { onPlanetStarChange(planet, it) },
                            isReadOnly = isReadOnly
                        )
                    }
                }

                // 11. தசா இருப்பு (Dasa Balance)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("தசா இருப்பு", color = HeaderBrown, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        ExposedDropdownMenuBox(
                            expanded = if (isReadOnly) false else dasaPlanetExpanded,
                            onExpandedChange = { if (!isReadOnly) dasaPlanetExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = dasaPlanet,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("கோ") },
                                trailingIcon = { if (!isReadOnly) ExposedDropdownMenuDefaults.TrailingIcon(expanded = dasaPlanetExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = dasaPlanetExpanded, onDismissRequest = { dasaPlanetExpanded = false }) {
                                listOf("சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு", "சுக்கிரன்", "சனி", "ராகு", "கேது").forEach { option ->
                                    DropdownMenuItem(text = { Text(option) }, onClick = { onDasaPlanetChange(planetShortNames[option] ?: option); dasaPlanetExpanded = false })
                                }
                            }
                        }
                        OutlinedTextField(value = dasaYears, onValueChange = onDasaYearsChange, label = { Text("y") }, modifier = Modifier.weight(0.5f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(value = dasaMonths, onValueChange = onDasaMonthsChange, label = { Text("m") }, modifier = Modifier.weight(0.5f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(value = dasaDays, onValueChange = onDasaDaysChange, label = { Text("d") }, modifier = Modifier.weight(0.5f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                }
                
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanetPositionRow(
    planet: String,
    selectedRasi: String,
    onRasiChange: (String) -> Unit,
    selectedStar: String,
    onStarChange: (String) -> Unit,
    isReadOnly: Boolean
) {
    var rasiExpanded by remember { mutableStateOf(false) }
    var starExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(planet, modifier = Modifier.weight(0.7f), fontSize = 12.sp, fontWeight = FontWeight.Bold)

        // Rasi Dropdown
        ExposedDropdownMenuBox(
            expanded = if (isReadOnly) false else rasiExpanded,
            onExpandedChange = { if (!isReadOnly) rasiExpanded = it },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = selectedRasi,
                onValueChange = {},
                readOnly = true,
                label = { Text("ராசி", fontSize = 10.sp) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp)
            )
            ExposedDropdownMenu(expanded = rasiExpanded, onDismissRequest = { rasiExpanded = false }) {
                DropdownMenuItem(text = { Text("-", fontSize = 11.sp) }, onClick = { onRasiChange(""); rasiExpanded = false })
                tamilRasis.forEach { option ->
                    DropdownMenuItem(text = { Text(option, fontSize = 11.sp) }, onClick = { onRasiChange(option); rasiExpanded = false })
                }
            }
        }

        // Star Dropdown
        ExposedDropdownMenuBox(
            expanded = if (isReadOnly) false else starExpanded,
            onExpandedChange = { if (!isReadOnly) starExpanded = it },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = selectedStar,
                onValueChange = {},
                readOnly = true,
                label = { Text("நட்சத்.", fontSize = 10.sp) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp)
            )
            ExposedDropdownMenu(expanded = starExpanded, onDismissRequest = { starExpanded = false }) {
                DropdownMenuItem(text = { Text("-", fontSize = 11.sp) }, onClick = { onStarChange(""); starExpanded = false })
                tamilNakshatras.forEach { option ->
                    DropdownMenuItem(text = { Text(option, fontSize = 11.sp) }, onClick = { onStarChange(option); starExpanded = false })
                }
            }
        }
    }
}



fun saveChart(
    context: Context,
    name: String,
    data: Map<Int, List<String>>,
    star: String,
    rasi: String,
    dob: String,
    tob: String,
    pob: String,
    chartType: String,
    longitude: String,
    latitude: String,
    dasaBalance: String,
    dasaPlanet: String,
    dasaYears: String,
    dasaMonths: String,
    dasaDays: String,
    lagnam: String,
    planetRasis: Map<String, String>,
    planetStars: Map<String, String>
) {
    try {
        val chart = ClientChart(name, data, star, rasi, dob, tob, pob, chartType, longitude, latitude, dasaBalance, dasaPlanet, dasaYears, dasaMonths, dasaDays, lagnam, planetRasis, planetStars)
        val jsonString = Json.encodeToString(chart)
        val fileName = "${name.replace(" ", "_")}.json"
        context.openFileOutput(fileName, Context.MODE_PRIVATE).use {
            it.write(jsonString.toByteArray())
        }
        Toast.makeText(context, "சேமிக்கப்பட்டது", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Error saving: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun handleHouseClick(houseNum: Int, selectedPlanet: String?, chartData: MutableMap<Int, List<String>>, onComplete: () -> Unit) {
    if (selectedPlanet != null) {
        val currentList = chartData[houseNum] ?: emptyList()
        if (!currentList.contains(selectedPlanet)) {
            if (currentList.size < 5) {
                // Remove from any other house first (optional: if planets are unique)
                chartData.keys.forEach { key ->
                    chartData[key] = chartData[key]?.filter { it != selectedPlanet } ?: emptyList()
                }
                chartData[houseNum] = currentList + selectedPlanet
                onComplete()
            } else {
                // Already 5 planets
            }
        }
    } else {
        chartData[houseNum] = emptyList()
    }
}

@Composable
fun ControlButtonsRow(onReset: () -> Unit, onSave: () -> Unit, isEnabled: Boolean = true) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(
            onClick = onReset,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF42A5F5)), // Blue as per image
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("🔄 அழி", color = Color.White, fontSize = 11.sp)
        }
        Button(
            onClick = { if (isEnabled) onSave() },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isEnabled) Color(0xFF4CAF50) else Color.Gray
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("💾 சேமி", color = Color.White, fontSize = 11.sp)
        }
    }
}

@Composable
fun PlanetSidebar(selectedPlanet: String?, onPlanetSelect: (String) -> Unit, onShowDetails: () -> Unit) {
    val planets = listOf("சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு", "சுக்கிரன்", "சனி", "ராகு", "கேது", "லக்கினம்")
    
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(planets) { planet ->
            val isSelected = selectedPlanet == planet
            val isLagnam = planet == "லக்கினம்"
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) DividerTan else if (isLagnam) LagnamBg else PlanetBlue.copy(alpha = 0.5f))
                    .border(
                        1.dp, 
                        if (isLagnam) LagnamRed else HouseBorder, 
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onPlanetSelect(planet) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = planet,
                    color = if (isLagnam) LagnamRed else HeaderBrown,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Details Button below Lagnam
        item {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onShowDetails,
                modifier = Modifier.fillMaxWidth().height(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HeaderBrown),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("📋 விவரங்கள்", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun RasiChartGrid(chartData: Map<Int, List<String>>, onHouseClick: (Int) -> Unit) {
    val layout = listOf(
        listOf(1, 2, 3, 4),
        listOf(12, 0, 0, 5),
        listOf(11, 0, 0, 6),
        listOf(10, 9, 8, 7)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DividerTan, RoundedCornerShape(8.dp))
            .padding(4.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            layout.forEach { row ->
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.forEach { houseNum ->
                        if (houseNum == 0) {
                            Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                        } else {
                            HouseCell(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                planets = chartData[houseNum] ?: emptyList(),
                                onClick = { onHouseClick(houseNum) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseCell(modifier: Modifier, planets: List<String>, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(4.dp))
            .border(1.dp, HouseBorder.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        FlowRow(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Center,
            maxItemsInEachRow = 3
        ) {
            planets.forEach { planet ->
                val isLagnam = planet == "லக்கினம்"
                val shortName = planetShortNames[planet] ?: planet.take(2)
                
                Box(
                    modifier = Modifier
                        .padding(1.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortName,
                        color = if (isLagnam) LagnamRed else HeaderBrown,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

class DateTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val out = StringBuilder()
        for (i in text.indices) {
            out.append(text[i])
            if (i == 1 || i == 3) out.append(":")
        }

        val dateOffsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 1) return offset
                if (offset <= 3) return offset + 1
                if (offset <= 8) return offset + 2
                return 10
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 2) return offset
                if (offset <= 5) return offset - 1
                if (offset <= 10) return offset - 2
                return 8
            }
        }

        return TransformedText(AnnotatedString(out.toString()), dateOffsetMapping)
    }
}

class TimeTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val out = StringBuilder()
        for (i in text.indices) {
            out.append(text[i])
            if (i == 1) out.append(":")
        }

        val timeOffsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 1) return offset
                if (offset <= 4) return offset + 1
                return 5
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 2) return offset
                if (offset <= 5) return offset - 1
                return 4
            }
        }

        return TransformedText(AnnotatedString(out.toString()), timeOffsetMapping)
    }
}

