package com.example.interfaces

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.ContextMenu
import android.view.MenuItem
import android.view.View
import android.widget.*
import java.util.Calendar

class FirstActivity : Activity() {
    private lateinit var nombre: EditText
    private lateinit var fecha: Button
    private lateinit var cita: TextView
    private var fechaElegida = ""
    private val prefs by lazy { getSharedPreferences("citas", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_first)
        val toolbar = findViewById<Toolbar>(R.id.toolbar_cita)
        toolbar.setNavigationIcon(R.drawable.ic_back)
        toolbar.setNavigationOnClickListener { finish() }
        nombre = findViewById(R.id.nombre)
        fecha = findViewById(R.id.fecha)
        cita = findViewById(R.id.cita)
        actualizarCita()
        registerForContextMenu(cita)
        fecha.setOnClickListener {
            val hoy = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                fechaElegida = "%02d/%02d/%04d".format(d, m + 1, y)
                fecha.text = fechaElegida
            }, hoy.get(Calendar.YEAR), hoy.get(Calendar.MONTH), hoy.get(Calendar.DAY_OF_MONTH)).show()
        }
        findViewById<Button>(R.id.guardar).setOnClickListener {
            val paciente = nombre.text.toString().trim()
            if (paciente.isEmpty() || fechaElegida.isEmpty()) {
                aviso("Completa el nombre y la fecha")
            } else {
                prefs.edit().putString("nombre", paciente).putString("fecha", fechaElegida).apply()
                actualizarCita()
                aviso("Cita guardada")
            }
        }
        findViewById<View>(R.id.popup).setOnClickListener { mostrarPopup(it) }
    }

    private fun actualizarCita() {
        val paciente = prefs.getString("nombre", "").orEmpty()
        cita.text = if (paciente.isEmpty()) "Sin cita registrada" else "$paciente — ${prefs.getString("fecha", "")}"
    }

    private fun mostrarPopup(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.menu_popup, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.editar -> {
                    nombre.setText(prefs.getString("nombre", ""))
                    fechaElegida = prefs.getString("fecha", "").orEmpty()
                    fecha.text = fechaElegida.ifEmpty { "Seleccionar fecha" }
                    nombre.requestFocus()
                    true
                }
                R.id.eliminar -> {
                    AlertDialog.Builder(this).setMessage("¿Eliminar la cita?")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Eliminar") { _, _ ->
                            prefs.edit().clear().apply()
                            nombre.text.clear()
                            fechaElegida = ""
                            fecha.text = "Seleccionar fecha"
                            actualizarCita()
                        }.show()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    override fun onCreateContextMenu(menu: ContextMenu, v: View, info: ContextMenu.ContextMenuInfo?) {
        super.onCreateContextMenu(menu, v, info)
        menu.setHeaderTitle("Cita")
        menuInflater.inflate(R.menu.menu_context, menu)
    }

    override fun onContextItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.detalles -> {
            AlertDialog.Builder(this).setTitle("Detalles").setMessage(cita.text)
                .setPositiveButton("Aceptar", null).show()
            true
        }
        R.id.copiar -> {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Cita", cita.text))
            aviso("Información copiada")
            true
        }
        else -> super.onContextItemSelected(item)
    }

    private fun aviso(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
    }
}
