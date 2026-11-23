package com.example.yolipos.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.yolipos.MainActivity
import com.example.yolipos.model.Comanda
import java.util.Locale
import java.util.Objects
import kotlin.math.abs

const val ID_CANAL_COMANDAS = "canal_comandas_yolipos"

fun crearCanalNotificacionComandas(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nombreCanal = "Comandas YoliPOS"
        val descripcionCanal = "Alertas de nuevas comandas y pedidos listos en cocina"
        val importancia = NotificationManager.IMPORTANCE_HIGH

        val canal = NotificationChannel(ID_CANAL_COMANDAS, nombreCanal, importancia).apply {
            description = descripcionCanal
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(canal)
    }
}

fun generarIdNotificacionComanda(comanda: Comanda): Int {
    val hashInvariable = Objects.hash(
        comanda.nombreCliente,
        comanda.origenPedido,
        comanda.montoTotal,
        comanda.detallesEspecificos
    )
    return 1000 + (abs(hashInvariable) % 900_000)
}

@SuppressLint("MissingPermission")
fun notificarEstadoComanda(context: Context, comanda: Comanda) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val tienePermiso = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!tienePermiso) return
    }

    val idNotificacion = generarIdNotificacionComanda(comanda)
    val gestorNotificaciones = NotificationManagerCompat.from(context)

    // Al entregar el pedido, limpiamos la notificación automáticamente
    if (comanda.estadoComanda.equals("Entregado", ignoreCase = true)) {
        gestorNotificaciones.cancel(idNotificacion)
        return
    }

    val tituloAlerta = when (comanda.estadoComanda) {
        "Pendiente" -> "Nueva comanda (${comanda.origenPedido}) • ${comanda.nombreCliente}"
        "En preparación" -> "En preparación • ${comanda.nombreCliente}"
        "Listo" -> "¡Pedido listo para entregar! • ${comanda.nombreCliente}"
        else -> "Comanda ${comanda.estadoComanda} • ${comanda.nombreCliente}"
    }

    val platillosLimpios = comanda.detallesEspecificos
        .trim()
        .removeSuffix(";")
    val cuerpoAlerta = String.format(
        Locale.US,
        "%s • Total: $%.2f",
        platillosLimpios,
        comanda.montoTotal
    )

    val intentAbrirApp = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val pendingIntent = PendingIntent.getActivity(
        context,
        idNotificacion,
        intentAbrirApp,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // Solo vibra/suena cuando entra nueva ("Pendiente") o cuando ya está lista ("Listo")
    val alertarConSonido = comanda.estadoComanda != "En preparación"

    val constructorNotificacion = NotificationCompat.Builder(context, ID_CANAL_COMANDAS)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(tituloAlerta)
        .setContentText(cuerpoAlerta)
        .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpoAlerta))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setOnlyAlertOnce(!alertarConSonido)
        .setAutoCancel(true)

    gestorNotificaciones.notify(idNotificacion, constructorNotificacion.build())
}