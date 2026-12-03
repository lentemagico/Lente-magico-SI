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
import com.example.lentemagicocompras.data.model.Proveedor
import com.example.lentemagicocompras.data.remote.RetrofitClient
import com.example.lentemagicocompras.viewmodel.AuthViewModel
import com.example.lentemagicocompras.viewmodel.AuthViewModelFactory
import com.example.lentemagicocompras.viewmodel.ProveedorViewModel
import com.example.lentemagicocompras.viewmodel.ProveedorViewModelFactory

class ProveedoresActivity : AppCompatActivity() {

    private val viewModel: ProveedorViewModel by viewModels {
        ProveedorViewModelFactory(RetrofitClient.createProveedores(applicationContext))
    }

    // Para cerrar sesión desde el menú lateral
    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModelFactory(applicationContext)
    }

    private lateinit var adapter: ProveedorAdapter
    private var listaCompleta: List<Proveedor> = emptyList()
    private var busqueda = ""

    // Opciones de los selectores (el id del tipo de documento es posición + 1)
    private val tiposDoc = listOf("NIT", "Cédula de Ciudadanía", "Cédula de Extranjería")
    private val tipos = listOf("Fabricante", "Distribuidor", "Mayorista", "Importador")
    private val estados = listOf("Activo", "Inactivo")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proveedores)

        DrawerNavigation.configurar(this) {
            authViewModel.logout {
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        }

        adapter = ProveedorAdapter(
            onEditar = { mostrarFormulario(it) },
            onEliminar = { confirmarEliminar(it) }
        )
        findViewById<RecyclerView>(R.id.rvProveedores).apply {
            layoutManager = LinearLayoutManager(this@ProveedoresActivity)
            adapter = this@ProveedoresActivity.adapter
        }

        findViewById<View>(R.id.btnAgregar).setOnClickListener { mostrarFormulario(null) }

        findViewById<EditText>(R.id.etBuscar).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                busqueda = s.toString()
                aplicarFiltro()
            }
        })

        viewModel.proveedores.observe(this) {
            listaCompleta = it
            findViewById<TextView>(R.id.tvTotal).text = it.size.toString()
            findViewById<TextView>(R.id.tvActivos).text = it.count { p -> p.activo }.toString()
            findViewById<TextView>(R.id.tvInactivos).text = it.count { p -> !p.activo }.toString()
            aplicarFiltro()
        }
        viewModel.mensaje.observe(this) { msg ->
            if (msg != null) {
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                viewModel.mensajeMostrado()
            }
        }

        viewModel.cargar()
    }

    // Filtra por razón social, contacto, NIT o tipo (igual que la web)
    private fun aplicarFiltro() {
        val q = busqueda.trim().lowercase()
        val filtrada = listaCompleta.filter {
            it.razonSocial.lowercase().contains(q) ||
                    (it.contacto ?: "").lowercase().contains(q) ||
                    it.nit.contains(q) ||
                    it.tipo.lowercase().contains(q)
        }
        adapter.submitList(filtrada)
        findViewById<View>(R.id.tvVacio).visibility =
            if (filtrada.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmarEliminar(p: Proveedor) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar eliminación")
            .setMessage("¿Seguro que deseas eliminar al proveedor ${p.razonSocial}? Esta acción no se puede deshacer.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Sí, eliminar") { _, _ -> viewModel.eliminar(p) }
            .show()
    }

    // proveedor == null -> crear; si no -> editar
    private fun mostrarFormulario(proveedor: Proveedor?) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_proveedor, null)
        val spTipoDoc = vista.findViewById<Spinner>(R.id.spTipoDoc)
        val etNit = vista.findViewById<EditText>(R.id.etNit)
        val etRazon = vista.findViewById<EditText>(R.id.etRazon)
        val etContacto = vista.findViewById<EditText>(R.id.etContacto)
        val etTelefono = vista.findViewById<EditText>(R.id.etTelefono)
        val etCorreo = vista.findViewById<EditText>(R.id.etCorreo)
        val spTipo = vista.findViewById<Spinner>(R.id.spTipo)
        val spEstado = vista.findViewById<Spinner>(R.id.spEstado)

        spTipoDoc.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tiposDoc)
        spTipo.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tipos)
        spEstado.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, estados)

        // Mismos filtros que la web: contacto solo letras; razón social letras, números y & . -
        etContacto.filters = arrayOf(InputFilter { src, _, _, _, _, _ ->
            if (src.all { it.isLetter() || it.isWhitespace() }) null else ""
        })
        etRazon.filters = arrayOf(InputFilter { src, _, _, _, _, _ ->
            if (src.all { it.isLetterOrDigit() || it.isWhitespace() || it in "&.-" }) null else ""
        })

        // Si es edición, precarga los datos
        if (proveedor != null) {
            spTipoDoc.setSelection((proveedor.idTipoDocumento - 1).coerceIn(0, tiposDoc.lastIndex))
            etNit.setText(proveedor.nit)
            etRazon.setText(proveedor.razonSocial)
            etContacto.setText(proveedor.contacto ?: "")
            etTelefono.setText(proveedor.telefono ?: "")
            etCorreo.setText(proveedor.correo ?: "")
            spTipo.setSelection(tipos.indexOf(proveedor.tipo).coerceAtLeast(0))
            spEstado.setSelection(if (proveedor.activo) 0 else 1)
        }

        val dialogo = AlertDialog.Builder(this)
            .setTitle(if (proveedor == null) "Nuevo proveedor" else "Modificar proveedor")
            .setView(vista)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(if (proveedor == null) "Registrar" else "Guardar cambios", null)
            .create()
        dialogo.show()

        // Listener propio: no se cierra si falta algo (Laravel exige todos los campos)
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if (etNit.text.isBlank() || etRazon.text.isBlank() ||
                etContacto.text.isBlank() || etTelefono.text.isBlank() ||
                etCorreo.text.isBlank()
            ) {
                Toast.makeText(this, "Todos los campos son obligatorios.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val nuevo = Proveedor(
                id = proveedor?.id,
                idTipoDocumento = spTipoDoc.selectedItemPosition + 1,
                nit = etNit.text.toString().trim(),
                razonSocial = etRazon.text.toString().trim(),
                contacto = etContacto.text.toString().trim(),
                telefono = etTelefono.text.toString().trim(),
                correo = etCorreo.text.toString().trim(),
                estado = estados[spEstado.selectedItemPosition],
                tipo = tipos[spTipo.selectedItemPosition]
            )
            viewModel.guardar(nuevo) { dialogo.dismiss() }
        }
    }
}

// ================== ADAPTER ==================
class ProveedorAdapter(
    private val onEditar: (Proveedor) -> Unit,
    private val onEliminar: (Proveedor) -> Unit
) : ListAdapter<Proveedor, ProveedorAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<Proveedor>() {
        override fun areItemsTheSame(a: Proveedor, b: Proveedor) = a.id == b.id
        override fun areContentsTheSame(a: Proveedor, b: Proveedor) = a == b
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val razon: TextView = v.findViewById(R.id.tvRazon)
        val estado: TextView = v.findViewById(R.id.tvEstado)
        val nit: TextView = v.findViewById(R.id.tvNit)
        val contacto: TextView = v.findViewById(R.id.tvContacto)
        val tipo: TextView = v.findViewById(R.id.tvTipo)
        val editar: View = v.findViewById(R.id.btnEditar)
        val eliminar: View = v.findViewById(R.id.btnEliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_proveedor, parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val p = getItem(position)
        h.razon.text = p.razonSocial
        h.nit.text = "NIT: ${p.nit}"
        h.contacto.text = "Contacto: ${p.contacto?.ifBlank { "---" } ?: "---"}"
        h.tipo.text = p.tipo

        // Verde si está activo, rojo si está inactivo
        val activo = p.activo
        h.estado.text = if (activo) "Activo" else "Inactivo"
        h.estado.backgroundTintList = ColorStateList.valueOf(
            Color.parseColor(if (activo) "#D1E7DD" else "#F8D7DA")
        )
        h.estado.setTextColor(Color.parseColor(if (activo) "#0F5132" else "#842029"))

        h.editar.setOnClickListener { onEditar(p) }
        h.eliminar.setOnClickListener { onEliminar(p) }
    }
}