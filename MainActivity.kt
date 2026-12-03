package com.example.ecanexo

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.example.ecanexo.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val api by lazy { EcanexoApiClient.api(this) }
    private val blue = Color.rgb(241, 239, 232)
    private val cyan = Color.rgb(12, 68, 124)
    private val cardBg = Color.WHITE
    private val green = Color.rgb(59, 109, 17)
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private var username = ""
    private var role = ""
    private var active = ""
    private var editingClient: Cliente? = null
    private val inputs = linkedMapOf<String, View>()
    private var clientOptions = emptyList<String>()
    private var materialOptions = listOf("Cartón", "Metales", "Vidrio", "Cobre", "Plástico")
    private var tariffs = emptyMap<String, Tarifa>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        username = intent.getStringExtra("usuario").orEmpty()
        role = intent.getStringExtra("rol").orEmpty()
        showHome()
    }

    private fun showHome() {
        active = ""
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(blue)
        }
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(24))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14)); background = rounded(Color.rgb(12,68,124), Color.rgb(12,68,124))
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.logo); scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Logo ECANEXO"
        }, LinearLayout.LayoutParams(dp(72), dp(72)))
        header.addView(TextView(this).apply {
            text = "ECANEXO\nSistema de Gestión de Reciclaje"
            textSize = 18f; setTextColor(Color.WHITE); setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(12), 0, 0, 0)
        })
        page.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })
        page.addView(TextView(this).apply {
            text = "Hola, $username · $role\nGestión de reciclaje y economía circular"
            textSize = 16f
            setTextColor(Color.rgb(68,68,65))
            setPadding(0, dp(6), 0, dp(18))
        })
        status = TextView(this).apply {
            setTextColor(Color.rgb(95, 94, 90))
            textSize = 14f
        }
        page.addView(status)
        val modules = listOf("Clientes", "Recicladores", "Solicitudes", "Pagos")
        modules.forEach { module ->
            val subtitle = when (module) {
                "Clientes" -> "Registrar, consultar y editar clientes"
                "Recicladores" -> "Consultar y registrar recicladores"
                "Solicitudes" -> "Programar la recolección de material"
                else -> "Registrar pagos según las tarifas de ECANEXO"
            }
            val button = Button(this).apply {
                text = "$module\n$subtitle"
                isAllCaps = false
                textSize = 16f
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setPadding(dp(18), dp(12), dp(18), dp(12))
                setTextColor(cyan)
                background = rounded(Color.WHITE, Color.rgb(211,209,199))
                elevation = dp(1).toFloat()
                setOnClickListener { openModule(module) }
            }
            page.addView(button, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        val logout = Button(this).apply {
            text = "Cerrar sesión"
            backgroundTintList = android.content.res.ColorStateList.valueOf(green)
            setTextColor(Color.WHITE)
            setOnClickListener {
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { runCatching { api.logout() } }
                    EcanexoApiClient.clearSession()
                    startActivity(android.content.Intent(this@MainActivity, LoginActivity::class.java))
                    finish()
                }
            }
        }
        page.addView(logout)
        scroll.addView(page)
        root.addView(scroll)
        setContentView(root)
    }

    private fun openModule(module: String) {
        active = module
        editingClient = null
        lifecycleScope.launch {
            status.text = "Cargando $module…"
            try {
                if (module == "Solicitudes" || module == "Pagos") {
                    clientOptions = withContext(Dispatchers.IO) { api.clientes().checkedData() }
                        .map { it.nombre }
                }
                if (module == "Pagos") {
                    val raw = withContext(Dispatchers.IO) { api.tarifas().checkedData() }
                    tariffs = raw.values.associateBy { plainMaterial(it.nombre).lowercase(Locale.ROOT) }
                }
                renderModule()
                loadRecords()
            } catch (e: Exception) {
                status.text = errorMessage(e)
            }
        }
    }

    private fun renderModule() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(blue) }
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(24))
        }
        val heading = TextView(this).apply {
            text = active
            textSize = 26f
            setTextColor(cyan)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        content.addView(heading)
        content.addView(TextView(this).apply {
            text = "Conectado a la información de ECANEXO"
            setTextColor(Color.rgb(95, 94, 90))
            textSize = 13f
            setPadding(0, dp(4), 0, dp(12))
        })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(cardBg, Color.rgb(211,209,199))
        }
        inputs.clear()
        when (active) {
            "Clientes" -> {
                addSelect(form, "tipoDoc", "Tipo de documento", listOf("CC", "NIT"))
                addText(form, "documento", "Número de documento", InputType.TYPE_CLASS_NUMBER)
                addText(form, "nombre", "Nombre")
                addText(form, "apellido", "Apellido")
                addText(form, "email", "Correo electrónico", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
                addText(form, "telefono", "Teléfono", InputType.TYPE_CLASS_PHONE)
                addSelect(form, "tipo", "Tipo de cliente", listOf("Externo", "Empresa", "Interno"))
            }
            "Recicladores" -> {
                addSelect(form, "tipoDoc", "Tipo de documento", listOf("CC", "PAS"))
                addText(form, "documento", "Número de documento", InputType.TYPE_CLASS_NUMBER)
                addText(form, "nombre", "Nombre")
                addText(form, "apellido", "Apellido")
                addText(form, "telefono", "Teléfono", InputType.TYPE_CLASS_PHONE)
                addText(form, "usuario", "Usuario del sistema")
            }
            "Solicitudes" -> {
                addSelect(form, "cliente", "Cliente", clientOptions)
                addMaterialChooser(form)
                addText(form, "cantidad", "Cantidad (kg)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
                addText(form, "fecha", "Fecha de entrega (AAAA-MM-DD)")
                addText(form, "hora", "Hora de entrega (HH:MM)")
            }
            "Pagos" -> {
                addSelect(form, "cliente", "Cliente", clientOptions)
                addSelect(form, "material", "Material", materialOptions)
                addText(form, "kg", "Peso (kg)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
                addText(form, "estimate", "Total estimado", InputType.TYPE_CLASS_TEXT)
                (inputs["estimate"] as EditText).apply { isFocusable = false; isClickable = false }
            }
        }
        val save = Button(this).apply {
            text = if (editingClient == null) "Guardar" else "Actualizar cliente"
            backgroundTintList = android.content.res.ColorStateList.valueOf(green)
            setTextColor(Color.WHITE)
            setOnClickListener { saveCurrent() }
        }
        form.addView(save)
        if (editingClient != null) form.addView(Button(this).apply {
            text = "Cancelar edición"
            setOnClickListener { editingClient = null; renderModule(); loadRecords() }
        })
        content.addView(form)
        status = TextView(this).apply {
            setTextColor(cyan)
            textSize = 14f
            setPadding(0, dp(8), 0, dp(8))
        }
        content.addView(status)
        content.addView(TextView(this).apply {
            text = "Registros en ECANEXO"
            textSize = 19f
            setTextColor(cyan)
            setPadding(0, dp(10), 0, dp(8))
        })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        list.id = android.view.View.generateViewId()
        content.addView(list)
        content.tag = list
        content.addView(Button(this).apply { text = "Volver al menú"; backgroundTintList = android.content.res.ColorStateList.valueOf(cyan); setTextColor(Color.WHITE); setOnClickListener { showHome() } })
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        inputs["material"]?.let { view ->
            if (view is Spinner) view.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, v: View?, position: Int, id: Long) { updateEstimate() }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }
        }
        inputs["kg"]?.let { view -> if (view is EditText) view.addTextChangedListener(SimpleTextWatcher { updateEstimate() }) }
    }

    private fun addText(parent: LinearLayout, key: String, label: String, type: Int = InputType.TYPE_CLASS_TEXT) {
        parent.addView(TextView(this).apply { text = label; setTextColor(Color.rgb(68,68,65)); textSize = 14f; setPadding(0, dp(8), 0, dp(2)) })
        val input = EditText(this).apply {
            hint = label
            inputType = type
            isSingleLine = true
            textSize = 15f
        }
        parent.addView(input, LinearLayout.LayoutParams(-1, -2))
        inputs[key] = input
    }

    private fun addSelect(parent: LinearLayout, key: String, label: String, choices: List<String>) {
        parent.addView(TextView(this).apply { text = label; setTextColor(Color.rgb(68,68,65)); textSize = 14f; setPadding(0, dp(8), 0, dp(2)) })
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, choices.ifEmpty { listOf("Sin opciones disponibles") })
        parent.addView(spinner, LinearLayout.LayoutParams(-1, dp(48)))
        inputs[key] = spinner
    }

    private fun addMaterialChooser(parent: LinearLayout) {
        parent.addView(TextView(this).apply { text = "Material (puedes escribir varios separados por coma)"; setTextColor(Color.rgb(68,68,65)); textSize = 14f; setPadding(0, dp(8), 0, dp(2)) })
        val edit = EditText(this).apply { hint = materialOptions.joinToString(", "); setText(materialOptions.firstOrNull().orEmpty()) }
        parent.addView(edit)
        inputs["materiales"] = edit
    }

    private fun value(key: String): String = when (val view = inputs[key]) {
        is EditText -> view.text.toString().trim()
        is Spinner -> view.selectedItem?.toString().orEmpty()
        else -> ""
    }

    private fun saveCurrent() {
        status.text = "Enviando a ECANEXO…"
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    when (active) {
                        "Clientes" -> {
                            val docType = value("tipoDoc")
                            val body = ClienteBody(
                                "${value("nombre")} ${value("apellido")}".trim(),
                                "$docType ${value("documento")}", value("tipo"), value("email"), value("telefono")
                            )
                            val edit = editingClient
                            if (edit == null) api.crearCliente(body).checkedData() else api.actualizarCliente(edit.id, body).checkedData()
                        }
                        "Recicladores" -> api.crearReciclador(RecicladorBody(
                            "${value("nombre")} ${value("apellido")}".trim(),
                            "${value("tipoDoc")} ${value("documento")}", value("telefono"), value("usuario")
                        )).checkedData()
                        "Solicitudes" -> api.crearSolicitud(SolicitudBody(
                            value("cliente"), value("materiales"), value("cantidad").toDoubleOrNull() ?: 0.0,
                            value("fecha"), value("hora")
                        )).checkedData()
                        "Pagos" -> api.crearPago(PagoBody(value("cliente"), value("material"), value("kg").toDoubleOrNull() ?: 0.0)).checkedData()
                    }
                }
                editingClient = null
                status.text = "Guardado en ECANEXO."
                renderModule()
                loadRecords()
            } catch (e: Exception) {
                status.text = errorMessage(e)
            }
        }
    }

    private fun loadRecords() {
        val list = content.tag as? LinearLayout ?: return
        list.removeAllViews()
        status.text = "Consultando ECANEXO…"
        lifecycleScope.launch {
            try {
                val records = withContext(Dispatchers.IO) {
                    when (active) {
                        "Clientes" -> api.clientes().checkedData().map { "${it.id} · ${it.nombre}\n${it.documento} · ${it.tipo} · ${it.telefono.orEmpty()}" to it }
                        "Recicladores" -> api.recicladores().checkedData().map { "${it.id} · ${it.nombre}\n${it.documento} · ${it.estado} · ${it.telefono.orEmpty()}" to it }
                        "Solicitudes" -> api.solicitudes().checkedData().map { "${it.id} · ${it.cliente}\n${it.material} · ${it.cantidadKg} kg · ${it.estado}\n${it.fecha.orEmpty()} ${it.hora.orEmpty()}" to it }
                        else -> api.pagos().checkedData().map { "${it.recibo} · ${it.cliente}\n${it.material} · $${String.format(Locale("es", "CO"), "%.2f", it.monto)} · ${it.estado}" to it }
                    }
                }
                if (records.isEmpty()) list.addView(TextView(this@MainActivity).apply { text = "No hay registros todavía."; setTextColor(Color.rgb(95, 94, 90)) })
                records.forEach { (text, record) ->
                    val card = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(10), dp(12), dp(8))
                        background = rounded(cardBg, Color.rgb(211,209,199))
                    }
                    card.addView(TextView(this@MainActivity).apply { setText(text); setTextColor(Color.rgb(68,68,65)); textSize = 15f })
                    val actions = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
                    if (active == "Clientes") actions.addView(Button(this@MainActivity).apply {
                        setText("Editar")
                        setOnClickListener { beginClientEdit(record as Cliente) }
                    })
                    val canDelete = active == "Clientes" || active == "Recicladores"
                    if (canDelete) actions.addView(Button(this@MainActivity).apply {
                        setText("Eliminar")
                        setOnClickListener { confirmDelete(record) }
                    })
                    if (canDelete) card.addView(actions)
                    list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
                }
                status.text = "${records.size} registro(s) cargado(s) desde ECANEXO."
            } catch (e: Exception) { status.text = errorMessage(e) }
        }
    }

    private fun beginClientEdit(cliente: Cliente) {
        editingClient = cliente
        renderModule()
        (inputs["tipoDoc"] as? Spinner)?.setSelection(if (cliente.documento.startsWith("NIT")) 1 else 0)
        (inputs["documento"] as? EditText)?.setText(cliente.documento.substringAfter(' '))
        val names = cliente.nombre.split(" ", limit = 2)
        (inputs["nombre"] as? EditText)?.setText(names.firstOrNull().orEmpty())
        (inputs["apellido"] as? EditText)?.setText(names.getOrNull(1).orEmpty())
        (inputs["email"] as? EditText)?.setText(cliente.email.orEmpty())
        (inputs["telefono"] as? EditText)?.setText(cliente.telefono.orEmpty())
        (inputs["tipo"] as? Spinner)?.setSelection(listOf("Externo", "Empresa", "Interno").indexOf(cliente.tipo).coerceAtLeast(0))
        loadRecords()
    }

    private fun confirmDelete(record: Any) {
        val isClient = record is Cliente
        AlertDialog.Builder(this)
            .setTitle("Eliminar registro")
            .setMessage("¿Deseas eliminar este registro de ECANEXO?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (isClient) api.eliminarCliente((record as Cliente).id).checkedData()
                            else api.eliminarReciclador((record as Reciclador).id).checkedData()
                        }
                        status.text = "Registro eliminado de ECANEXO."
                        loadRecords()
                    } catch (e: Exception) { status.text = errorMessage(e) }
                }
            }.show()
    }

    private fun updateEstimate() {
        val kg = value("kg").toDoubleOrNull() ?: 0.0
        val material = value("material")
        val rate = tariffs[material.lowercase(Locale.ROOT)]?.precioKg ?: 0.0
        (inputs["estimate"] as? EditText)?.setText("$${String.format(Locale("es", "CO"), "%,.2f", kg * rate)}")
    }

    private fun plainMaterial(label: String) = label.replace(Regex("^[^A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+\\s*"), "").trim()
    private fun rounded(color: Int, stroke: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(14).toFloat(); setStroke(dp(1), stroke) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun errorMessage(error: Exception): String = when (error) {
        is java.net.UnknownHostException, is java.net.ConnectException -> "No se pudo conectar con la API ECANEXO. Comprueba que el servidor esté activo."
        else -> error.message ?: "Ocurrió un error al consultar ECANEXO."
    }

    private fun <T> retrofit2.Response<ApiEnvelope<T>>.checkedData(): T {
        val envelope = body()
        if (!isSuccessful || envelope?.success != true || envelope.data == null) {
            throw IllegalStateException(envelope?.message ?: "Error HTTP ${code()} al consultar ECANEXO.")
        }
        return envelope.data
    }
}

private class SimpleTextWatcher(private val changed: () -> Unit) : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = changed()
    override fun afterTextChanged(s: android.text.Editable?) = Unit
}


