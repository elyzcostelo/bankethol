package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AimsDatabase
import com.example.data.repository.AimsRepository
import com.example.data.session.SessionManager
import com.example.ui.components.CopperplateHeader
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminCoordinatorScreen
import com.example.ui.screens.PortalGatewayScreen
import com.example.ui.screens.StudentAppScreen
import com.example.ui.screens.StudentAuthScreen
import com.example.ui.state.AimsRoutes
import com.example.ui.state.SessionBootstrapState
import com.example.ui.theme.AimsBanquetTheme
import com.example.ui.viewmodel.AimsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AimsDatabase.getInstance(applicationContext)
        val sessionManager = SessionManager(applicationContext)
        val repository = AimsRepository(
            studentDao = db.studentDao(),
            adminDao = db.adminDao(),
            bookingDao = db.bookingDao(),
            sessionManager = sessionManager
        )

        setContent {
            AimsBanquetTheme {
                val viewModel: AimsViewModel = viewModel(
                    factory = AimsViewModel.provideFactory(repository)
                )
                AimsBanquetAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AimsBanquetAppRoot(viewModel: AimsViewModel) {
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()
    val adminAutoLogin by viewModel.adminAutoLoginEnabled.collectAsStateWithLifecycle()
    val studentTab by viewModel.studentTab.collectAsStateWithLifecycle()
    val bookingFormState by viewModel.bookingForm.collectAsStateWithLifecycle()
    val studentBookings by viewModel.currentStudentBookings.collectAsStateWithLifecycle()
    val approvedBookings by viewModel.approvedBookings.collectAsStateWithLifecycle()
    val liveStudentProfile by viewModel.liveStudentProfile.collectAsStateWithLifecycle()
    val calendarYear by viewModel.calendarYear.collectAsStateWithLifecycle()
    val calendarMonth by viewModel.calendarMonth.collectAsStateWithLifecycle()
    val selectedDateIso by viewModel.selectedCalendarDateIso.collectAsStateWithLifecycle()
    val coordinatorUiState by viewModel.coordinatorUiState.collectAsStateWithLifecycle()

    when (val session = sessionState) {
        SessionBootstrapState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(14.dp))
                    CopperplateHeader(
                        text = "AIMS Banquet Hall",
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Restoring session…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        else -> {
            val navController = rememberNavController()

            LaunchedEffect(session) {
                when (session) {
                    is SessionBootstrapState.AuthenticatedStudent -> {
                        if (navController.currentDestination?.route != AimsRoutes.ROUTE_STUDENT_APP) {
                            navController.navigate(AimsRoutes.ROUTE_STUDENT_APP) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                    is SessionBootstrapState.AuthenticatedAdmin -> {
                        if (navController.currentDestination?.route != AimsRoutes.ROUTE_ADMIN_APP) {
                            navController.navigate(AimsRoutes.ROUTE_ADMIN_APP) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                    SessionBootstrapState.Unauthenticated -> {
                        val currentRoute = navController.currentDestination?.route
                        if (currentRoute == AimsRoutes.ROUTE_STUDENT_APP || currentRoute == AimsRoutes.ROUTE_ADMIN_APP) {
                            navController.navigate(AimsRoutes.ROUTE_PORTAL_GATEWAY) {
                                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                    SessionBootstrapState.Loading -> Unit
                }
            }

            val startDestination = when (session) {
                is SessionBootstrapState.AuthenticatedStudent -> AimsRoutes.ROUTE_STUDENT_APP
                is SessionBootstrapState.AuthenticatedAdmin -> AimsRoutes.ROUTE_ADMIN_APP
                else -> AimsRoutes.ROUTE_PORTAL_GATEWAY
            }

            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                composable(AimsRoutes.ROUTE_PORTAL_GATEWAY) {
                    PortalGatewayScreen(
                        onOpenStudentApp = {
                            viewModel.clearAuthError()
                            navController.navigate(AimsRoutes.ROUTE_STUDENT_AUTH)
                        },
                        onOpenAdminApp = {
                            viewModel.clearAuthError()
                            navController.navigate(AimsRoutes.ROUTE_ADMIN_AUTH)
                        }
                    )
                }

                composable(AimsRoutes.ROUTE_STUDENT_AUTH) {
                    StudentAuthScreen(
                        authState = authUiState,
                        onToggleMode = viewModel::toggleStudentAuthMode,
                        onLogin = viewModel::loginStudent,
                        onRegister = viewModel::registerStudent,
                        onBackToGateway = {
                            viewModel.clearAuthError()
                            navController.popBackStack()
                        }
                    )
                }

                composable(AimsRoutes.ROUTE_ADMIN_AUTH) {
                    AdminAuthScreen(
                        authState = authUiState,
                        autoLoginEnabled = adminAutoLogin,
                        onTriggerAutoLogin = viewModel::triggerAutomaticAdminLogin,
                        onCancelAutoLogin = viewModel::cancelAutoAdminLogin,
                        onToggleAutoLogin = viewModel::setAdminAutoLoginEnabled,
                        onManualLogin = viewModel::loginAdmin,
                        onBackToGateway = {
                            viewModel.clearAuthError()
                            navController.popBackStack()
                        }
                    )
                }

                composable(AimsRoutes.ROUTE_STUDENT_APP) {
                    val student = (session as? SessionBootstrapState.AuthenticatedStudent)?.student
                        ?: liveStudentProfile
                    if (student != null) {
                        StudentAppScreen(
                            student = student,
                            activeTab = studentTab,
                            studentBookings = studentBookings,
                            approvedBookings = approvedBookings,
                            calendarYear = calendarYear,
                            calendarMonth = calendarMonth,
                            selectedCalendarDateIso = selectedDateIso,
                            bookingFormState = bookingFormState,
                            onSelectTab = viewModel::selectStudentTab,
                            onSelectCalendarDate = viewModel::selectCalendarDate,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onEventTitleChange = viewModel::updateEventTitle,
                            onOrganizationChange = viewModel::updateOrganization,
                            onVenueChange = viewModel::updateVenue,
                            onDateChange = viewModel::updateBookingDate,
                            onStartTimeChange = viewModel::updateStartTime,
                            onEndTimeChange = viewModel::updateEndTime,
                            onGuestCountChange = viewModel::updateGuestCount,
                            onSetupNotesChange = viewModel::updateSetupNotes,
                            onSubmitBooking = viewModel::submitBooking,
                            onCancelPendingBooking = viewModel::cancelPendingBooking,
                            onLogout = { viewModel.logout() }
                        )
                    }
                }

                composable(AimsRoutes.ROUTE_ADMIN_APP) {
                    val admin = (session as? SessionBootstrapState.AuthenticatedAdmin)?.admin
                    if (admin != null) {
                        AdminCoordinatorScreen(
                            admin = admin,
                            uiState = coordinatorUiState,
                            autoLoginEnabled = adminAutoLogin,
                            onSelectFilter = viewModel::setAdminFilter,
                            onReviewBooking = viewModel::reviewBooking,
                            onToggleAutoLogin = viewModel::setAdminAutoLoginEnabled,
                            onDismissFeedback = viewModel::clearAdminFeedback,
                            onLogout = { viewModel.logout() }
                        )
                    }
                }
            }
        }
    }
}
