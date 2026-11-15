package pt.isec.a2024152576.cityfix.ui.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import pt.isec.a2024152576.cityfix.model.ProfileType
import pt.isec.a2024152576.cityfix.ui.screens.LoginScreen
import pt.isec.a2024152576.cityfix.ui.screens.RegisterScreen
import pt.isec.a2024152576.cityfix.viewmodel.AuthViewModel

fun NavGraphBuilder.authGraph(
    navController: NavController,
    authViewModel: AuthViewModel,
    onContinueAnonymous: () -> Unit
) {
    composable<LoginRoute> {
        val state by authViewModel.loginState.collectAsStateWithLifecycle()

        LoginScreen(
            state = state,
            onEmailChange = authViewModel::onLoginEmailChange,
            onPasswordChange = authViewModel::onLoginPasswordChange,
            onLoginClick = authViewModel::login,
            onRegisterCitizenClick = {
                authViewModel.initRegister(ProfileType.CITIZEN)
                navController.navigate(RegisterRoute(ProfileType.CITIZEN))
            },
            onRegisterOperatorClick = {
                authViewModel.initRegister(ProfileType.OPERATOR)
                navController.navigate(RegisterRoute(ProfileType.OPERATOR))
            },
            onContinueAnonymousClick = onContinueAnonymous,
            onForgotPasswordClick = {
                if (state.email.isNotBlank()) {
                    navController.navigate(ResetPasswordRoute(state.email))
                }
            }
        )
    }

    composable<RegisterRoute> { backStack ->
        val route = backStack.toRoute<RegisterRoute>()
        val state by authViewModel.registerState.collectAsStateWithLifecycle()

        LaunchedEffect(route.profileType) {
            authViewModel.initRegister(route.profileType)
        }

        LaunchedEffect(state.isSuccess) {
            if (state.isSuccess) {
                navController.popBackStack()
            }
        }

        RegisterScreen(
            state = state,
            onNameChange = authViewModel::onRegisterNameChange,
            onEmailChange = authViewModel::onRegisterEmailChange,
            onPhoneChange = authViewModel::onRegisterPhoneChange,
            onNifChange = authViewModel::onRegisterNifChange,
            onPasswordChange = authViewModel::onRegisterPasswordChange,
            onConfirmPasswordChange = authViewModel::onRegisterConfirmPasswordChange,
            onImpactDetectionChange = authViewModel::onRegisterImpactDetectionChange,
            onSelectLocationClick = {
                authViewModel.onRegisterLocationSelected(40.2096, -8.4195)
            },
            onSubmitClick = authViewModel::register,
            onBackClick = { navController.navigateUp() }
        )
    }
}