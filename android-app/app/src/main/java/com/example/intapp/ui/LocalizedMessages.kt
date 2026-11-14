package com.example.intapp.ui

import com.example.intapp.data.repository.Language
fun localizedServerMessage(message: String, language: Language): String {
    val m = message.lowercase()
    val cannotReachServer = listOf(
        "unknownhostexception", "connectexception", "failed to connect", "connection refused",
        "econnrefused", "timed out", "timeout", "no route to host", "unable to resolve host"
    ).any(m::contains)
    if (cannotReachServer) {
        return if (language == Language.FR) {
            "Serveur INT injoignable. Vérifiez votre connexion Internet et réessayez."
        } else {
            "Can’t reach the INT server. Check your internet connection and try again."
        }
    }
    if (language == Language.EN) return message
    return when {
        "invalid email or password" in m -> "Adresse e-mail ou mot de passe incorrect."
        "your server session is no longer valid" in m -> "Votre session serveur n’est plus valide. Reconnectez-vous."
        "please enter your full name" in m -> "Saisissez votre nom complet."
        "enter a valid email address" in m || "email and verification purpose are required" in m -> "Saisissez une adresse e-mail valide."
        "password must be at least 6 characters" in m -> "Le mot de passe doit contenir au moins 6 caractères."
        "passwords do not match" in m -> "Les mots de passe ne correspondent pas."
        "enter the 6-digit verification code" in m || "verification details are required" in m -> "Saisissez le code de vérification à 6 chiffres reçu par e-mail."
        "invalid verification code" in m -> "Code de vérification invalide."
        "invalid reset code" in m -> "Code de réinitialisation invalide."
        "6-digit password reset code" in m -> "Saisissez le code de réinitialisation à 6 chiffres."
        "verification code expired" in m -> "Le code a expiré. Demandez-en un nouveau."
        "account with this email already exists" in m -> "Un compte existe déjà avec cette adresse e-mail."
        "unable to send verification email" in m -> "Impossible d’envoyer l’e-mail de vérification."
        "unable to send reset code" in m -> "Impossible d’envoyer le code de réinitialisation."
        "unable to verify code" in m -> "Impossible de vérifier le code."
        "verification email sent" in m -> "E-mail de vérification envoyé."
        "resend is still in sender verification mode" in m -> "Resend est encore en mode de vérification de l’expéditeur. Utilisez le code de développement affiché ou vérifiez un domaine d’envoi dans Resend."
        "email api is not configured" in m -> "L’API d’e-mail n’est pas configurée. Vérifiez la configuration serveur d’envoi des e-mails."
        "waiting for admin" in m || "waiting for administrator" in m -> "Votre compte attend l’approbation d’un administrateur."
        "account was rejected" in m -> "Ce compte a été refusé. Contactez l’administrateur."
        "account with this email already exists" in m -> "Un compte existe déjà avec cette adresse e-mail."
        "name, email, and password are required" in m -> "Le nom, l’adresse e-mail et le mot de passe sont obligatoires."
        "email and password are required" in m -> "L’adresse e-mail et le mot de passe sont obligatoires."
        "administrator access is required" in m -> "L’accès administrateur est requis."
        "administrator or staff access is required" in m -> "L’accès est réservé au personnel ou aux administrateurs."
        "assign a class" in m -> "Attribuez une classe avant de vérifier ce compte."
        "choose a valid class" in m -> "Choisissez une classe valide."
        "your account must be assigned to a class" in m -> "Votre compte doit d’abord être associé à une classe."
        "your class is not available" in m -> "Votre classe n’est pas disponible pour cette année scolaire."
        "you can only view subjects for your assigned class" in m -> "Vous pouvez consulter uniquement les matières de votre classe."
        "a verified account is required" in m -> "Un compte vérifié est requis."
        "server request failed" in m || "server returned an empty response" in m -> "Le serveur n’a pas pu terminer la demande. Réessayez."
        "unable to sign in" in m || "sign in failed" in m -> "Connexion impossible. Réessayez."
        "unable to sign in with google" in m || "google did not return a valid sign-in token" in m -> "Connexion avec Google impossible. Réessayez."
        "google sign-in needs to be configured" in m -> "La connexion Google doit être configurée pour cette application."
        "unable to reset password" in m -> "Impossible de réinitialiser le mot de passe."
        "unable to create account" in m || "account creation failed" in m -> "Création du compte impossible. Réessayez."
        "unable to update account" in m -> "Modification du compte impossible. Réessayez."
        "unable to update account profile" in m -> "Modification du profil impossible. Réessayez."
        "unable to load" in m -> "Chargement impossible. Vérifiez votre connexion et réessayez."
        "unable to save" in m -> "Enregistrement impossible. Vérifiez votre connexion et réessayez."
        "2 mb" in m || "2 mo" in m -> "Choisissez une image de 2 Mo maximum."
        "jpg, png, or webp" in m -> "Choisissez une image JPG, PNG ou WEBP."
        "unable to read the selected image" in m -> "Impossible de lire l’image sélectionnée. Choisissez-en une autre."
        "resource not found" in m -> "Cette ressource est introuvable. Actualisez les données."
        "session has expired" in m -> "Votre session a expiré. Connectez-vous à nouveau."
        else -> message
    }
}
