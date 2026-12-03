package com.example.lentemagicocompras

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lentemagicocompras.Loginactivity.LoginActivity
import com.example.lentemagicocompras.data.model.Categoria
import com.example.lentemagicocompras.data.remote.RetrofitClient
import com.example.lentemagicocompras.viewmodel.AuthViewModel
import com.example.lentemagicocompras.viewmodel.AuthViewModelFactory
import com.example.lentemagicocompras.viewmodel.CategoriaViewModel
import com.example.lentemagicocompras.viewmodel.CategoriaViewModelFactory

class CategoriasActivity : AppCompatActivity() {

    private val viewModel: CategoriaViewModel by viewModels {
        CategoriaViewModelFactory(RetrofitClient.createCategorias(applicationContext))
    }

    // Para cerrar sesión desde el menú lateral
    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModelFactory(applicationContext)
    }

    private lateinit var adapter: CategoriaAdapter
    private var listaCompleta: List<Categoria> = emptyList()
    private var busqueda = ""

    private val estados = listOf("Activo", "Inactivo")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categorias)

        // Menú lateral, insets, botón atrás y botón de inicio
        DrawerNavigation.configurar(this) {
            authViewModel.logout {
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        }

        adapter = CategoriaAdapter(
            onEditar = { mostrarFormulario(it) },
            onEliminar = { confirmarEliminar(it) }
        )
        findViewById<RecyclerView>(R.id.rvCategorias).apply {
            layoutManager = LinearLayoutManager(this@CategoriasActivity)
            adapter = this@CategoriasActivity.adapter
        }

        findViewById<View>(R.id.btnAgregar).setOnClickListener { mostrarFormulario(null) }

        // Búsqueda en vivo
        findViewById<EditText>(R.id.etBuscar).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                busqueda = s.toString()
                aplicarFiltro()
            }
        })

        viewModel.categorias.observe(this) {
            listaCompleta = it
            findViewById<TextView>(R.id.tvTotal).text = it.size.toString()
            findViewById<TextView>(R.id.tvActivas).text = it.count { c -> c.activa }.toString()
            findViewById<TextView>(R.id.tvInactivas).text = it.count { c -> !c.activa }.toString()
            aplicarFiltro()
        }
        viewModel.mensaje.observe(this) { msg ->
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                viewModel.mensajeMostrado()
            }
        }

        viewModel.cargar()
    }

    // Filtra por nombre o descripción (igual que la web)
    private fun aplicarFiltro() {
        val q = busqueda.trim().lowercase()
        val filtrada = listaCompleta.filter {
            it.nombre.lowercase().contains(q) ||
                    (it.descripcion ?: "").lowercase().contains(q)
        }
        adapter.submitList(filtrada)
        findViewById<View>(R.id.tvVacio).visibility =
            if (filtrada.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmarEliminar(c: Categoria) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar eliminación")
            .setMessage("¿Seguro que deseas eliminar la categoría ${c.nombre}? Esta acción no se puede deshacer.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Sí, eliminar") { _, _ -> viewModel.eliminar(c) }
            .show()
    }

    // categoria == null -> crear; si no -> editar
    private fun mostrarFormulario(categoria: Categoria?) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_categoria, null)
        val etNombre = vista.findViewById<EditText>(R.id.etNombre)
        val etDescripcion = vista.findViewById<EditText>(R.id.etDescripcion)
        val spEstado = vista.findViewById<Spinner>(R.id.spEstado)

        spEstado.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, estados)

        // Igual que la web: el nombre solo admite letras y espacios
        etNombre.filters = arrayOf(InputFilter { src, _, _, _, _, _ ->
            if (src.all { it.isLetter() || it.isWhitespace() }) null else ""
        })

        // Si es edición, precarga los datos
        if (categoria != null) {
            etNombre.setText(categoria.nombre)
            etDescripcion.setText(categoria.descripcion ?: "")
            spEstado.setSelection(if (categoria.activa) 0 else 1)
        }

        val dialogo = AlertDialog.Builder(this)
            .setTitle(if (categoria == null) "Agregar nueva categoría" else "Editando categoría")
            .setView(vista)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(if (categoria == null) "Agregar categoría" else "Guardar cambios", null)
            .create()
        dialogo.show()

        // Listener propio para que no se cierre si faltan datos (Laravel exige ambos)
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if (etNombre.text.isBlank() || etDescripcion.text.isBlank()) {
                Toast.makeText(this, "El nombre y la descripción son obligatorios.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val nueva = Categoria(
                id = categoria?.id,
                nombre = etNombre.text.toString().trim(),
                descripcion = etDescripcion.text.toString().trim(),
                estado = estados[spEstado.selectedItemPosition]
            )
            viewModel.guardar(nueva) { dialogo.dismiss() }
        }
    }
}

// ================== ADAPTER ==================
class CategoriaAdapter(
    private val onEditar: (Categoria) -> Unit,
    private val onEliminar: (Categoria) -> Unit
) : ListAdapter<Categoria, CategoriaAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<Categoria>() {
        override fun areItemsTheSame(a: Categoria, b: Categoria) = a.id == b.id
        override fun areContentsTheSame(a: Categoria, b: Categoria) = a == b
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val id: TextView = v.findViewById(R.id.tvId)
        val nombre: TextView = v.findViewById(R.id.tvNombre)
        val descripcion: TextView = v.findViewById(R.id.tvDescripcion)
        val estado: TextView = v.findViewById(R.id.tvEstado)
        val editar: View = v.findViewById(R.id.btnEditar)
        val eliminar: View = v.findViewById(R.id.btnEliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_categoria, parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val c = getItem(position)
        h.id.text = "#${c.id ?: "-"}"
        h.nombre.text = c.nombre
        h.descripcion.text = c.descripcion?.ifBlank { "Sin descripción" } ?: "Sin descripción"

        // Verde si está activa, gris si está inactiva (colores de la web)
        val activo = c.activa
        h.estado.text = if (activo) "Activo" else "Inactivo"
        h.estado.backgroundTintList = ColorStateList.valueOf(
            Color.parseColor(if (activo) "#D1FAE5" else "#F3F4F6")
        )
        h.estado.setTextColor(Color.parseColor(if (activo) "#065F46" else "#374151"))

        h.editar.setOnClickListener { onEditar(c) }
        h.eliminar.setOnClickListener { onEliminar(c) }
    }
}