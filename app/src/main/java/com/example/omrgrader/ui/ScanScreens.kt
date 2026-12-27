package com.example.omrgrader.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Size as AndroidSize
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.example.omrgrader.data.ScanRecord
import com.example.omrgrader.data.Student
import com.example.omrgrader.data.config
import com.example.omrgrader.data.gradeAnswers
import com.example.omrgrader.data.yearLabel
import com.example.omrgrader.scan.Scanner
import com.example.omrgrader.template.TemplateBuilder
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import java.util.concurrent.Executors
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ScanPickScreen(vm: AppViewModel, nav: NavController) {
    val exams by vm.exams.collectAsState()
    val results by vm.allResults.collectAsState()
    Screen("Scan") { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Which exam are you scanning?", style = MaterialTheme.typography.titleMedium)
            if (exams.isEmpty()) EmptyState("No exams yet", "Create an exam first, then come back to scan its sheets.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exams, key = { it.id }) { ex ->
                    GlassCard(onClick = { nav.navigate("camera/${ex.id}") }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(ex.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${yearLabel(ex.yearLevel)} · Section ${ex.section} · ${results.count { it.examId == ex.id }} scanned",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private class SheetHit(val points: List<Pair<Float, Float>>, val imgW: Int, val imgH: Int)

private class GuideRect(val left: Float, val top: Float, val w: Float, val h: Float)

private fun guideRect(vw: Float, vh: Float): GuideRect {
    val aspect = 182f / 269f
    var h = vh * 0.86f
    var w = h * aspect
    if (w > vw * 0.92f) {
        w = vw * 0.92f
        h = w / aspect
    }
    return GuideRect((vw - w) / 2, (vh - h) / 2, w, h)
}

/** 0 = no sheet seen, 1 = sheet seen but not inside the frame, 2 = sheet fills the frame. */
private fun fitState(hit: SheetHit?, vw: Float, vh: Float): Int {
    if (hit == null || vw <= 0f || vh <= 0f) return 0
    val g = guideRect(vw, vh)
    val s = max(vw / hit.imgW, vh / hit.imgH)              // PreviewView fills and centre-crops
    val ox = (vw - hit.imgW * s) / 2f
    val oy = (vh - hit.imgH * s) / 2f
    val pts = hit.points.map { (nx, ny) -> (nx * hit.imgW * s + ox) to (ny * hit.imgH * s + oy) }
    val tol = g.w * 0.04f
    val inside = pts.all { (x, y) ->
        x >= g.left - tol && x <= g.left + g.w + tol && y >= g.top - tol && y <= g.top + g.h + tol
    }
    val spanW = pts.maxOf { it.first } - pts.minOf { it.first }
    val spanH = pts.maxOf { it.second } - pts.minOf { it.second }
    return if (inside && spanW >= g.w * 0.8f && spanH >= g.h * 0.8f) 2 else 1
}

/** Looks for the four corner markers in each preview frame and reports how well the sheet fits the frame. */
private class SheetAnalyzer(val viewSize: FloatArray, val report: (Int) -> Unit) : ImageAnalysis.Analyzer {
    private var streak = 0

    override fun analyze(image: ImageProxy) {
        var state = 0
        try {
            val plane = image.planes[0]
            val w = image.width
            val h = image.height
            val stride = plane.rowStride
            val buf = plane.buffer
            val bytes = ByteArray(buf.remaining())
            buf.get(bytes)
            val mat = Mat(h, w, CvType.CV_8UC1)
            if (stride == w) {
                mat.put(0, 0, bytes)
            } else {
                val row = ByteArray(w)
                for (y in 0 until h) {
                    System.arraycopy(bytes, y * stride, row, 0, w)
                    mat.put(y, 0, row)
                }
            }
            val upright = Mat()
            when (image.imageInfo.rotationDegrees) {
                90 -> Core.rotate(mat, upright, Core.ROTATE_90_CLOCKWISE)
                180 -> Core.rotate(mat, upright, Core.ROTATE_180)
                270 -> Core.rotate(mat, upright, Core.ROTATE_90_COUNTERCLOCKWISE)
                else -> mat.copyTo(upright)
            }
            mat.release()
            val pts = Scanner.findCorners(upright)
            val hit = pts?.let { p ->
                SheetHit(p.map { (it.x / upright.cols()).toFloat() to (it.y / upright.rows()).toFloat() }, upright.cols(), upright.rows())
            }
            upright.release()
            state = fitState(hit, viewSize[0], viewSize[1])
        } catch (e: Exception) {
            state = 0
        } finally {
            image.close()
        }
        // Two good frames in a row before turning red, so the frame doesn't flicker.
        streak = if (state == 2) streak + 1 else 0
        report(if (state == 2 && streak < 2) 1 else state)
    }
}

@Composable
fun CameraScreen(vm: AppViewModel, nav: NavController, examId: Long) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val exam by remember(examId) { vm.db.exams().observe(examId) }.collectAsState(initial = null)
    val results by remember(examId) { vm.db.results().forExam(examId) }.collectAsState(initial = emptyList<ScanRecord>())

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.CAMERA) }

    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }
    val analysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setTargetResolution(AndroidSize(720, 960))
            .build()
    }
    val viewSize = remember { FloatArray(2) }
    var fit by remember { mutableIntStateOf(0) }
    DisposableEffect(analysis) {
        val executor = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        analysis.setAnalyzer(executor, SheetAnalyzer(viewSize) { st -> main.execute { fit = st } })
        onDispose {
            analysis.clearAnalyzer()
            executor.shutdown()
        }
    }

    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val ready = fit == 2
    val frameColor = if (ready) Color(0xFFFF2D2D) else Color.White

    Screen(exam?.title ?: "Scan", onBack = { nav.popBackStack() }) { pad ->
        Box(
            Modifier.padding(pad).fillMaxSize().background(Color.Black)
                .onSizeChanged { viewSize[0] = it.width.toFloat(); viewSize[1] = it.height.toFloat() }
        ) {
            if (!granted) {
                Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Camera permission is needed to scan sheets.", color = Color.White)
                    Button(onClick = { permission.launch(Manifest.permission.CAMERA) }, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Allow camera")
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PreviewView(ctx).also { previewView ->
                            val future = ProcessCameraProvider.getInstance(ctx)
                            future.addListener({
                                val provider = future.get()
                                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, analysis)
                            }, ContextCompat.getMainExecutor(ctx))
                        }
                    },
                )
                Canvas(Modifier.fillMaxSize()) {
                    val g = guideRect(size.width, size.height)
                    val m = 28f
                    drawRect(frameColor, Offset(g.left, g.top), Size(g.w, g.h), style = Stroke(if (ready) 8f else 3f))
                    listOf(Offset(g.left, g.top), Offset(g.left + g.w - m, g.top), Offset(g.left, g.top + g.h - m)).forEach {
                        drawRect(frameColor, it, Size(m, m))
                    }
                    drawCircle(frameColor, m / 2, Offset(g.left + g.w - m / 2, g.top + g.h - m / 2))
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x99000000)).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${results.size} scanned", color = Color.White)
                    Text(
                        error ?: when (fit) {
                            2 -> "Ready. Tap Capture."
                            1 -> "Sheet found. Fit all four corner markers inside the frame."
                            else -> "Looking for the four black corner markers…"
                        },
                        color = if (error != null) Color(0xFFFFB4AB) else if (ready) Color(0xFFFF8A80) else Color.White,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (busy) {
                        CircularProgressIndicator(Modifier.padding(top = 8.dp))
                    } else {
                        Button(
                            modifier = Modifier.padding(top = 8.dp),
                            container = if (ready) Color(0xFFE5251B) else null,
                            onClick = {
                                val ex = exam ?: return@Button
                                busy = true
                                error = null
                                imageCapture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bitmap = image.toBitmap()
                                            image.close()
                                            scope.launch {
                                                val outcome = withContext(Dispatchers.Default) {
                                                    Scanner.scan(bitmap, TemplateBuilder.build(ex.config()))
                                                }
                                                busy = false
                                                if (outcome == null) {
                                                    error = "Couldn't find all four markers. Hold the phone flat above the sheet and try again."
                                                } else {
                                                    vm.pending = PendingScan(examId, outcome)
                                                    nav.navigate("scanresult/$examId")
                                                }
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            busy = false
                                            error = "Capture failed. Try again."
                                        }
                                    },
                                )
                            },
                        ) { Text("Capture") }
                    }
                }
            }
        }
    }
}

@Composable
fun ScanResultScreen(vm: AppViewModel, nav: NavController, examId: Long) {
    val p = vm.pending
    if (p == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    val exam by remember(examId) { vm.db.exams().observe(examId) }.collectAsState(initial = null)
    val keys by remember(examId) { vm.db.keys().forExam(examId) }.collectAsState(initial = emptyList())
    val roster by vm.students.collectAsState()
    var editIndex by remember { mutableStateOf<Int?>(null) }
    var picking by remember { mutableStateOf(false) }

    val ex = exam
    if (ex == null) {
        Screen("Scan result") { }
        return
    }
    val cfg = ex.config()

    LaunchedEffect(p, roster) {
        if (p.student == null) p.student = roster.find { it.studentId == p.outcome.id }
        if (p.setCode == null) p.setCode = p.outcome.setIndex?.let { cfg.setCodes.getOrNull(it) }
    }

    val key = keys.find { it.setCode == p.setCode }?.answers
    val score = if (key == null) 0 else gradeAnswers(p.answers, key, cfg.questionCount)
    val flagged = p.answers.indices.filter { p.answers[it] == '-' || p.answers[it] == '*' }
    val student = p.student

    Screen("Scan result", onBack = { vm.pending = null; nav.popBackStack() }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    if (student != null) {
                        Text(student.name, style = MaterialTheme.typography.titleMedium)
                        Text("ID ${student.studentId} · ${student.code} · ${student.section}", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Student not found", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        Text("Read ID: ${p.outcome.id}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { picking = true }) { Text(if (student == null) "Choose student" else "Change student") }
                }
            }

            Text("Exam set", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cfg.setCodes.forEach { s ->
                    FilterChip(selected = p.setCode == s, onClick = { p.setCode = s }, label = { Text("Set $s") })
                }
            }

            if (key == null) {
                Text(
                    if (p.setCode == null) "Pick the exam set." else "Set ${p.setCode} has no answer key yet. Add one under Answer keys.",
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text("$score / ${cfg.questionCount}", style = MaterialTheme.typography.headlineMedium)
            }

            if (flagged.isNotEmpty()) {
                Text("Needs a look", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    flagged.chunked(3).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { i ->
                                FilterChip(
                                    selected = false, onClick = { editIndex = i },
                                    label = { Text("Q${i + 1} ${if (p.answers[i] == '*') "double" else "blank"}") },
                                )
                            }
                        }
                    }
                }
                Text("Tap a flag to set the answer by hand.", style = MaterialTheme.typography.bodySmall)
            }

            Text("Scanning this student again replaces the earlier sheet.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.pending = null; nav.popBackStack() }, modifier = Modifier.weight(1f)) { Text("Retake") }
                Button(
                    modifier = Modifier.weight(1.4f),
                    enabled = student != null && key != null && p.setCode != null,
                    onClick = {
                        val st = student ?: return@Button
                        vm.saveScan(
                            ScanRecord(
                                examId = examId, studentId = st.studentId, studentName = st.name, section = st.section,
                                setCode = p.setCode ?: return@Button, answers = p.answers.joinToString(""),
                                score = score, total = cfg.questionCount,
                            )
                        ) {
                            vm.pending = null
                            nav.popBackStack()
                        }
                    },
                ) { Text("Accept and next") }
            }
        }
    }

    editIndex?.let { i ->
        AlertDialog(
            onDismissRequest = { editIndex = null },
            title = { Text("Question ${i + 1}") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until cfg.choicesPerQuestion) {
                        val letter = 'A' + c
                        OutlinedButton(onClick = { p.answers[i] = letter; editIndex = null }) { Text(letter.toString()) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { p.answers[i] = '-'; editIndex = null }) { Text("Leave blank") } },
            dismissButton = { TextButton(onClick = { editIndex = null }) { Text("Cancel") } },
        )
    }

    if (picking) {
        var query by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Choose student") },
            text = {
                Column {
                    OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text("Search name or ID") })
                    LazyColumn(Modifier.padding(top = 8.dp)) {
                        items(roster.filter { query.isBlank() || it.name.contains(query, true) || it.studentId.contains(query, true) }.take(50)) { s: Student ->
                            TextButton(onClick = { p.student = s; picking = false }, modifier = Modifier.fillMaxWidth()) {
                                Text("${s.name} · ${s.studentId}")
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        )
    }
}
