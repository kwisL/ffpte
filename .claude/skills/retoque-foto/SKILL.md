---
name: retoque-foto
description: Analiza una foto y prepara el prompt de retoque profesional (look cámara full frame) para pegar en un editor de imagen con IA. Úsala cuando suba una foto o pida retocar, mejorar o dar look profesional a una imagen.
---

Claude no edita los píxeles: analiza la foto y entrega el prompt listo para pegar en la herramienta de imagen (ChatGPT, Gemini, Photoshop IA, etc.).

1. Si no ha subido la foto, pídela. Si no dice el estilo, pregunta cuál (una sola pregunta) y propón el más adecuado según la foto.
2. Analiza la foto en 4 puntos breves: dirección de la luz, balance de color, profundidad del fondo y encuadre. Di qué mejorarías.
3. Entrega el prompt del estilo elegido (abajo), adaptado con lo que has visto en el análisis.
4. Siempre termina el prompt con: «Mantén el rostro, el cuerpo y la ropa sin cambios.» (en producto: «Mantén el producto, logo y texto sin cambios.»).

## Estilos

**1. Retrato 85 mm (por defecto)**
«Actúa como un retocador fotográfico profesional. Edita la foto para que parezca tomada con una cámara de formato completo y un lente de 85 mm. Analiza la dirección de la luz, el balance de color, la profundidad del fondo y el encuadre. Aplica una profundidad de campo natural, luces y sombras equilibradas, colores realistas y un encuadre limpio. Mantén el rostro, el cuerpo y la ropa sin cambios.»

**2. Lifestyle 35 mm** (persona en su entorno, negocio, local)
«Actúa como un retocador fotográfico profesional. Edita la foto para que parezca tomada con una cámara de formato completo y un lente de 35 mm a f/2. Conserva el contexto del entorno con un desenfoque suave, luz natural cálida, colores realistas y un encuadre limpio con aire alrededor del sujeto. Mantén el rostro, el cuerpo y la ropa sin cambios.»

**3. Cinematográfico** (reels, portadas de YouTube)
«Actúa como un colorista y retocador profesional. Edita la foto para que parezca un fotograma de cine rodado con lente anamórfica de 50 mm: contraste suave, sombras con detalle, tonos teal & orange sutiles, ligera viñeta y grano fino. Mantén el rostro, el cuerpo y la ropa sin cambios.»

**4. Producto 100 mm macro** (clientes, e-commerce)
«Actúa como un retocador de fotografía de producto. Edita la foto para que parezca tomada con cámara de formato completo y lente macro de 100 mm: nitidez total en el producto, fondo limpio y desenfocado, luz de estudio suave con reflejos controlados y colores fieles. Mantén el producto, logo y texto sin cambios.»

**5. Editorial blanco y negro**
«Actúa como un retocador fotográfico profesional. Convierte la foto a un blanco y negro editorial como tomado con cámara de formato completo y lente de 85 mm: negros profundos, blancos limpios, rango tonal amplio, grano fino y luz direccional marcada. Mantén el rostro, el cuerpo y la ropa sin cambios.»

5. Si es para un cliente, guarda el prompt usado en su archivo de `contexto/clientes/` para repetir el mismo look.
