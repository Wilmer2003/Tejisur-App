package com.app_moviles.tejisurapp.produccion.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.app_moviles.tejisurapp.RolTejisur
import com.app_moviles.tejisurapp.logistica.model.PerfilLogistica

// IMPORTS OFICIALES DE FIREBASE
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

import com.app_moviles.tejisurapp.MainActivity
import com.app_moviles.tejisurapp.R
import com.app_moviles.tejisurapp.databinding.LoginTejisurBinding

class LoginFragment : Fragment() {

    private var _binding: LoginTejisurBinding? = null
    private val binding get() = checkNotNull(_binding)

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = LoginTejisurBinding.inflate(inflater, container, false)

        // Inicializar servicios de Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarListeners()
    }

    private fun configurarListeners() = with(binding) {
        btnIniciarSesion.setOnClickListener { intentarLogin() }

        etContrasena.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                intentarLogin()
                true
            } else false
        }

        etUsuario.doAfterTextChanged { etUsuario.error = null }
        etContrasena.doAfterTextChanged { etContrasena.error = null }
    }

    private fun intentarLogin() {
        val usuario = binding.etUsuario.text.toString().trim()
        val contrasena = binding.etContrasena.text.toString().trim()

        if (!binding.btnIniciarSesion.isEnabled || !camposValidos(usuario, contrasena)) return

        binding.btnIniciarSesion.isEnabled = false
        auth.signInWithEmailAndPassword(usuario, contrasena).addOnCompleteListener { task ->
            val vista = _binding ?: return@addOnCompleteListener
            val sesion = if (task.isSuccessful) task.result?.user?.uid else null
            if (sesion != null) {
                consultarRolYRedirigir(sesion)
            } else {
                vista.btnIniciarSesion.isEnabled = true
                vista.etContrasena.text?.clear()
                Toast.makeText(requireContext(), R.string.sesion_credenciales_invalidas, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun consultarRolYRedirigir(uid: String) {
        database.getReference("usuarios").child(uid).get().addOnCompleteListener { consulta ->
            val vista = _binding ?: return@addOnCompleteListener
            if (auth.currentUser?.uid != uid) {
                vista.btnIniciarSesion.isEnabled = true
                return@addOnCompleteListener
            }
            val datos = if (consulta.isSuccessful) consulta.result else null
            val rol = datos?.child("rol")?.value as? String
            if (RolTejisur.desde(rol) == null) {
                auth.signOut()
                vista.btnIniciarSesion.isEnabled = true
                val mensaje = if (consulta.isSuccessful) R.string.sesion_sin_rol else R.string.sesion_error_perfil
                Toast.makeText(requireContext(), mensaje, Toast.LENGTH_LONG).show()
                return@addOnCompleteListener
            }
            val nombre = (datos?.child("nombre")?.value as? String)?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.email.orEmpty()
            (requireActivity() as MainActivity).iniciarSesion(PerfilLogistica(nombre, checkNotNull(rol)))
        }
    }

    private fun camposValidos(usuario: String, contrasena: String): Boolean {
        with(binding) {
            etUsuario.error = if (usuario.isEmpty()) getString(R.string.login_error_usuario_requerido) else null
            etContrasena.error = if (contrasena.isEmpty()) getString(R.string.login_error_contrasena_requerida) else null

            when {
                usuario.isEmpty() -> etUsuario.requestFocus()
                contrasena.isEmpty() -> etContrasena.requestFocus()
            }
        }
        return usuario.isNotEmpty() && contrasena.isNotEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
