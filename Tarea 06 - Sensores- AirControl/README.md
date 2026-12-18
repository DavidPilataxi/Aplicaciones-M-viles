# AirControl

AirControl permite seguir una receta de panqueques y controlar la música sin tocar la pantalla. Con la aplicación abierta, basta con pasar la mano sobre el teléfono, agitarlo o girarlo.

<p align="center">
  <img src="./home.png" alt="Pantalla de inicio de AirControl" width="280">
</p>

## Sensores utilizados

- **Luz ambiental** (`TYPE_LIGHT`). Detecta las sombras que produce la mano al pasar sobre el sensor.
- **Acelerómetro** (`TYPE_ACCELEROMETER`). Mide la aceleración en los ejes X, Y y Z para reconocer sacudidas.
- **Giroscopio** (`TYPE_GYROSCOPE`). Detecta el sentido de giro del teléfono para ajustar el volumen.

## Instalación

- Descarga y extrae el ZIP del proyecto.
- Abre la carpeta `AirControl` en Android Studio.
- Conecta el teléfono y pulsa **Run** o genera el APK desde **Build** e instálalo en el dispositivo.

## Funcionalidades

### Inicio

Activa la detección con el sensor de luz descubierto. En todas las pantallas puedes consultar la guía y los dos últimos gestos reconocidos con su hora.

### Cocina

- **Una pasada** avanza al siguiente paso de la receta.
- **Dos pasadas rápidas** vuelven al paso anterior.
- **Una sacudida** reinicia la receta desde los ingredientes.

### Multimedia

Concede acceso a las notificaciones, inicia una canción en tu reproductor y vuelve a AirControl.

- **Una pasada** cambia a la siguiente canción.
- **Dos pasadas rápidas** vuelven a la canción anterior.
- **Para pausar o reanudar**, cubre el sensor entre 1,1 y 2,5 segundos y retira la mano.
- **Una sacudida** reinicia la pista si el reproductor permite volver al inicio.
- **Gira el teléfono** como un volante hacia la derecha para subir el volumen o hacia la izquierda para bajarlo.

### Sensores

Muestra las lecturas en tiempo real, los valores X, Y y Z y las gráficas de luz y movimiento. Permite recalibrar la luz cuando cambia la iluminación.

### Ajustes

Desde el menú de tres puntos se puede cambiar la sensibilidad, activar el tema oscuro y configurar la vibración que confirma cada gesto.

## Librerías y funcionamiento

La interfaz utiliza **Jetpack Compose** y **Material 3**. **Kotlin Coroutines** actualiza la información del reproductor.

El reconocimiento de gestos se basa en `SensorManager` y `SensorEventListener`. AirControl compara la luz con el valor calibrado, mide la duración de las sombras y analiza los picos de aceleración y el sentido de giro. Según el módulo activo, ejecuta la acción correspondiente. `MediaController` controla la reproducción y `AudioManager` ajusta el volumen.
