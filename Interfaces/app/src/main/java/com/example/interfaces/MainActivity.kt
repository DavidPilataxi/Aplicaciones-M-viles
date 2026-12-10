package com.example.interfaces

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.SearchView
import android.widget.Toast
import android.widget.Toolbar

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setActionBar(findViewById<Toolbar>(R.id.toolbar))
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        val search = menu.findItem(R.id.menu_buscar).actionView as SearchView
        search.queryHint = "Buscar cita..."
        search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextChange(newText: String): Boolean = false
            override fun onQueryTextSubmit(query: String): Boolean {
                val prefs = getSharedPreferences("citas", MODE_PRIVATE)
                val nombre = prefs.getString("nombre", "").orEmpty()
                val fecha = prefs.getString("fecha", "").orEmpty()
                val resultado = if (nombre.isNotBlank() &&
                    (nombre.contains(query, true) || fecha.contains(query, true)))
                    "$nombre — $fecha" else "No se encontraron citas"
                AlertDialog.Builder(this@MainActivity).setTitle("Resultado")
                    .setMessage(resultado).setPositiveButton("Aceptar", null).show()
                search.clearFocus()
                return true
            }
        })
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.menu_salir -> { finish(); true }
        R.id.menu_agendar -> { startActivity(Intent(this, FirstActivity::class.java)); true }
        R.id.menu_opciones -> {
            AlertDialog.Builder(this).setTitle("Opciones")
                .setMessage("Interfaces · Práctica de tres tipos de menús")
                .setPositiveButton("Aceptar", null).show()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }
}
