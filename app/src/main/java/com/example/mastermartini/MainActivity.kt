package com.example.mastermartini

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mastermartini.data.AlmacenamientoLocal
import com.example.mastermartini.data.remote.EventosSesion
import com.example.mastermartini.data.remote.RetrofitClient
import com.example.mastermartini.ui.components.BarraNavegacion
import com.example.mastermartini.ui.components.itemsNavegacion
import com.example.mastermartini.ui.screens.BuscarScreen
import com.example.mastermartini.ui.screens.CapacitacionDetalleScreen
import com.example.mastermartini.ui.screens.CapacitacionesScreen
import com.example.mastermartini.ui.screens.DetalleScreen
import com.example.mastermartini.ui.screens.EncuestaScreen
import com.example.mastermartini.ui.screens.FavoritosScreen
import com.example.mastermartini.ui.screens.GestionClientesScreen
import com.example.mastermartini.ui.screens.GestionUsuariosScreen
import com.example.mastermartini.ui.screens.RecuperarPasswordScreen
import com.example.mastermartini.ui.screens.HomeScreen
import com.example.mastermartini.ui.screens.LoginScreen
import com.example.mastermartini.ui.screens.PanelIndicadoresScreen
import com.example.mastermartini.ui.screens.PerfilScreen
import com.example.mastermartini.ui.screens.PlanProScreen
import com.example.mastermartini.ui.screens.PoliticaPrivacidadScreen
import com.example.mastermartini.ui.screens.PreguntasPendientesScreen
import com.example.mastermartini.ui.screens.ProductoDetalleScreen
import com.example.mastermartini.ui.screens.ProductosScreen
import com.example.mastermartini.ui.screens.RecetasScreen
import com.example.mastermartini.ui.screens.RegistroScreen
import com.example.mastermartini.ui.screens.SolicitudesPanelScreen
import com.example.mastermartini.ui.theme.MasterMartiniTheme
import com.example.mastermartini.viewmodel.BuscarViewModel
import com.example.mastermartini.viewmodel.CapacitacionDetalleViewModel
import com.example.mastermartini.viewmodel.CapacitacionesViewModel
import com.example.mastermartini.viewmodel.DetalleViewModel
import com.example.mastermartini.viewmodel.EncuestaViewModel
import com.example.mastermartini.viewmodel.FavoritosViewModel
import com.example.mastermartini.viewmodel.GestionClientesViewModel
import com.example.mastermartini.viewmodel.GestionUsuariosViewModel
import com.example.mastermartini.viewmodel.RecuperarPasswordViewModel
import com.example.mastermartini.viewmodel.HomeViewModel
import com.example.mastermartini.viewmodel.LoginViewModel
import com.example.mastermartini.viewmodel.PanelIndicadoresViewModel
import com.example.mastermartini.viewmodel.PerfilViewModel
import com.example.mastermartini.viewmodel.PlanProViewModel
import com.example.mastermartini.viewmodel.PreguntasPendientesViewModel
import com.example.mastermartini.viewmodel.ProductoDetalleViewModel
import com.example.mastermartini.viewmodel.ProductosViewModel
import com.example.mastermartini.viewmodel.RecetasViewModel
import com.example.mastermartini.viewmodel.RegistroViewModel
import com.example.mastermartini.viewmodel.SolicitudCotizacionViewModel
import com.example.mastermartini.viewmodel.SolicitudesPanelViewModel
import kotlinx.coroutines.launch

// Actividad principal que configura la navegación y la barra inferior de la app
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RetrofitClient.configurarSesion(this)
        // Una sesión guardada antes del JWT (sin token) se cierra: la app parte en el login
        AlmacenamientoLocal(this).cerrarSesionSinToken()

        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            MasterMartiniTheme {
                val navController = rememberNavController()
                val registroViewModel: RegistroViewModel = viewModel(factory = RegistroViewModel.Factory)
                val snackbarHostState = remember { SnackbarHostState() }
                // Para mostrar avisos que siguen después de navegar (ej. "Tu cuenta fue eliminada")
                val scope = rememberCoroutineScope()

                // Si el servidor rechaza el token, vuelve al login limpiando la pila y avisa al usuario
                LaunchedEffect(Unit) {
                    EventosSesion.sesionExpirada.collect {
                        registroViewModel.cargarPerfilGuardado()
                        navController.navigate("login") {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                        snackbarHostState.showSnackbar(
                            message = "Tu sesión expiró, vuelve a iniciar sesión",
                            duration = SnackbarDuration.Long
                        )
                    }
                }

                val entradaActual by navController.currentBackStackEntryAsState()
                val rutaActual = entradaActual?.destination?.route

                val rutasConBarra = itemsNavegacion.map { item -> item.ruta }
                val mostrarBarra = rutaActual in rutasConBarra

                fun navegarASeccion(ruta: String) {
                    navController.navigate(ruta) {
                        popUpTo("home") { saveState = true }
                        launchSingleTop = true
                         restoreState = true
                    }
                }

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (mostrarBarra) {
                            BarraNavegacion(
                                rutaActual = rutaActual,
                                onNavegar = { ruta -> navegarASeccion(ruta) }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "login",
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                    ) {
                        composable("login") {
                            val loginViewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
                            LoginScreen(
                                viewModel = loginViewModel,
                                onLoginExitoso = {
                                    registroViewModel.cargarPerfilGuardado()
                                    navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onIrARegistro = {
                                    registroViewModel.prepararNuevoRegistro()
                                    navController.navigate("registro")
                                },
                                onOlvidePassword = {
                                    navController.navigate("recuperar")
                                }
                            )
                        }

                        composable("recuperar") {
                            val recuperarViewModel: RecuperarPasswordViewModel =
                                viewModel(factory = RecuperarPasswordViewModel.Factory)
                            RecuperarPasswordScreen(
                                viewModel = recuperarViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable("registro") {
                            RegistroScreen(
                                viewModel = registroViewModel,
                                onRegistroCompletado = {
                                    val rutaAnterior = navController.previousBackStackEntry?.destination?.route

                                    if (rutaAnterior == null || rutaAnterior == "login") {
                                        navController.navigate("home") {
                                            popUpTo("registro") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.popBackStack()
                                    }
                                },
                                onVerPrivacidad = { navController.navigate("privacidad") }
                            )
                        }

                        // Política de privacidad: se abre desde el Registro y el Perfil (no necesita sesión)
                        composable("privacidad") {
                            PoliticaPrivacidadScreen(onVolver = { navController.popBackStack() })
                        }

                        composable("home") {
                            val homeViewModel: HomeViewModel = viewModel()
                            HomeScreen(
                                viewModel = homeViewModel,
                                nombreUsuario = registroViewModel.obtenerNombreGuardado(),
                                nombreNegocio = registroViewModel.obtenerNombreNegocioGuardado(),
                                rubroUsuario = registroViewModel.obtenerRubroGuardado(),
                                rutUsuario = registroViewModel.obtenerRutGuardado(),
                                correoUsuario = registroViewModel.obtenerCorreoGuardado(),
                                onEditarDatos = {
                                    registroViewModel.cargarPerfilGuardado()
                                    navController.navigate("registro")
                                },
                                onIrAEncuesta = { navController.navigate("encuesta") },
                                onVerDetalle = { id -> navController.navigate("detalle/$id") },
                                onVerProductos = { navController.navigate("productos") },
                                onBuscar = { navController.navigate("buscar") },
                                onVerCapacitacion = { id -> navController.navigate("capacitacion/$id") }
                            )
                        }

                        composable(
                            route = "detalle/{cursoId}",
                            arguments = listOf(navArgument("cursoId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val cursoId = backStackEntry.arguments?.getInt("cursoId") ?: 0
                            val detalleViewModel: DetalleViewModel = viewModel()
                            // Formulario "Solicitar cotización" de esta pantalla
                            val solicitudViewModel: SolicitudCotizacionViewModel =
                                viewModel(factory = SolicitudCotizacionViewModel.Factory)
                            DetalleScreen(
                                cursoId = cursoId,
                                viewModel = detalleViewModel,
                                solicitudViewModel = solicitudViewModel,
                                onVolver = { navController.popBackStack() },
                                onVerProducto = { id -> navController.navigate("producto/$id") },
                                onVerPlanPro = { navController.navigate("plan-pro") }
                            )
                        }

                        composable("productos") {
                            val productosViewModel: ProductosViewModel = viewModel()
                            ProductosScreen(
                                viewModel = productosViewModel,
                                onVolver = { navController.popBackStack() },
                                onVerProducto = { id -> navController.navigate("producto/$id") }
                            )
                        }

                        composable(
                            route = "producto/{productoId}",
                            arguments = listOf(navArgument("productoId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val productoId = backStackEntry.arguments?.getInt("productoId") ?: 0
                            val productoDetalleViewModel: ProductoDetalleViewModel = viewModel()
                            // Formulario "Solicitar cotización" de esta pantalla
                            val solicitudViewModel: SolicitudCotizacionViewModel =
                                viewModel(factory = SolicitudCotizacionViewModel.Factory)
                            ProductoDetalleScreen(
                                productoId = productoId,
                                viewModel = productoDetalleViewModel,
                                solicitudViewModel = solicitudViewModel,
                                onVolver = { navController.popBackStack() },
                                onVerReceta = { id -> navController.navigate("detalle/$id") }
                            )
                        }

                        composable("encuesta") {
                            val encuestaViewModel: EncuestaViewModel = viewModel()
                            EncuestaScreen(
                                encuestaViewModel = encuestaViewModel,
                                onVolverHome = { navController.popBackStack() }
                            )
                        }

                        composable("recetas") {
                            val recetasViewModel: RecetasViewModel = viewModel()
                            RecetasScreen(
                                viewModel = recetasViewModel,
                                onVerDetalle = { id -> navController.navigate("detalle/$id") },
                                onBuscar = { navController.navigate("buscar") }
                            )
                        }

                        composable("buscar") {
                            val buscarViewModel: BuscarViewModel = viewModel()
                            BuscarScreen(
                                viewModel = buscarViewModel,
                                onVerDetalle = { id -> navController.navigate("detalle/$id") },
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable("cursos") {
                            val capacitacionesViewModel: CapacitacionesViewModel = viewModel()
                            CapacitacionesScreen(
                                viewModel = capacitacionesViewModel,
                                onVerCapacitacion = { id -> navController.navigate("capacitacion/$id") },
                                onVerPlanPro = { navController.navigate("plan-pro") }
                            )
                        }

                        composable(
                            route = "capacitacion/{capacitacionId}",
                            arguments = listOf(navArgument("capacitacionId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val capacitacionId = backStackEntry.arguments?.getInt("capacitacionId") ?: 0
                            val capacitacionDetalleViewModel: CapacitacionDetalleViewModel = viewModel()
                            CapacitacionDetalleScreen(
                                capacitacionId = capacitacionId,
                                viewModel = capacitacionDetalleViewModel,
                                onVolver = { navController.popBackStack() },
                                onVerProducto = { id -> navController.navigate("producto/$id") },
                                onEditar = { id -> navController.navigate("panel/editar-curso/$id") },
                                onEliminado = { navController.popBackStack() },
                                onVerPlanPro = { navController.navigate("plan-pro") }
                            )
                        }

                        composable("favoritos") {
                            val favoritosViewModel: FavoritosViewModel = viewModel()
                            FavoritosScreen(
                                viewModel = favoritosViewModel,
                                onVerDetalle = { id -> navController.navigate("detalle/$id") },
                                onIrARecetas = { navegarASeccion("recetas") }
                            )
                        }

                        composable("perfil") {
                            val perfilViewModel: PerfilViewModel = viewModel()
                            PerfilScreen(
                                viewModel = perfilViewModel,
                                onEditarDatos = {
                                    registroViewModel.cargarPerfilGuardado()
                                    navController.navigate("registro")
                                },
                                onIrAEncuesta = { navController.navigate("encuesta") },
                                onCerrarSesion = {
                                    perfilViewModel.cerrarSesion()
                                    registroViewModel.cargarPerfilGuardado()
                                    navController.navigate("login") {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                },
                                onAbrirPanel = { ruta -> navController.navigate(ruta) },
                                onVerPlanPro = { navController.navigate("plan-pro") },
                                onVerPrivacidad = { navController.navigate("privacidad") },
                                // Cuenta borrada: login limpiando la pila y aviso abajo
                                onCuentaEliminada = {
                                    registroViewModel.cargarPerfilGuardado()
                                    navController.navigate("login") {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            message = "Tu cuenta fue eliminada",
                                            duration = SnackbarDuration.Long
                                        )
                                    }
                                }
                            )
                        }

                        // Beneficios del Plan Pro: se llega desde Cursos, Perfil y los candados
                        composable("plan-pro") {
                            val planProViewModel: PlanProViewModel = viewModel()
                            PlanProScreen(
                                viewModel = planProViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        // Indicadores de Admin y Ventas; "Ver clientes por vencer" abre Clientes con ese filtro
                        composable("panel/indicadores") {
                            val panelIndicadoresViewModel: PanelIndicadoresViewModel =
                                viewModel(factory = PanelIndicadoresViewModel.Factory)
                            PanelIndicadoresScreen(
                                viewModel = panelIndicadoresViewModel,
                                onVolver = { navController.popBackStack() },
                                onVerPorVencer = { navController.navigate("panel/clientes?porVencer=true") }
                            )
                        }

                        // "panel/clientes" sigue funcionando: porVencer es opcional y parte en false
                        composable(
                            route = "panel/clientes?porVencer={porVencer}",
                            arguments = listOf(
                                navArgument("porVencer") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { backStackEntry ->
                            val porVencer = backStackEntry.arguments?.getBoolean("porVencer") ?: false
                            val gestionClientesViewModel: GestionClientesViewModel =
                                viewModel(factory = GestionClientesViewModel.crearFactory(soloPorVencer = porVencer))
                            GestionClientesScreen(
                                viewModel = gestionClientesViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable("panel/usuarios") {
                            val gestionUsuariosViewModel: GestionUsuariosViewModel =
                                viewModel(factory = GestionUsuariosViewModel.Factory)
                            GestionUsuariosScreen(
                                viewModel = gestionUsuariosViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }
                        composable("panel/preguntas") {
                            val preguntasPendientesViewModel: PreguntasPendientesViewModel =
                                viewModel(factory = PreguntasPendientesViewModel.Factory)
                            PreguntasPendientesScreen(
                                viewModel = preguntasPendientesViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        // Solicitudes de cotización: solo Ventas y Administrador la ven en su panel
                        composable("panel/solicitudes") {
                            val solicitudesPanelViewModel: SolicitudesPanelViewModel =
                                viewModel(factory = SolicitudesPanelViewModel.Factory)
                            SolicitudesPanelScreen(
                                viewModel = solicitudesPanelViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable("panel/crear-curso") {
                            val crearCursoViewModel: com.example.mastermartini.viewmodel.CrearCursoViewModel = viewModel()
                            com.example.mastermartini.ui.screens.CrearCursoScreen(
                                viewModel = crearCursoViewModel,
                                onVolver = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "panel/editar-curso/{capacitacionId}",
                            arguments = listOf(navArgument("capacitacionId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val capacitacionId = backStackEntry.arguments?.getInt("capacitacionId") ?: 0
                            val editarCursoViewModel: com.example.mastermartini.viewmodel.CrearCursoViewModel = viewModel()
                            com.example.mastermartini.ui.screens.CrearCursoScreen(
                                viewModel = editarCursoViewModel,
                                onVolver = { navController.popBackStack() },
                                capacitacionId = capacitacionId
                            )
                        }
                    }
                }
            }
        }
    }
}
