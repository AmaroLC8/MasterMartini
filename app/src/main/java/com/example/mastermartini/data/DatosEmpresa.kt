package com.example.mastermartini.data

// Constantes globales de configuración comercial, contacto y recursos externos
object DatosEmpresa {

    const val URL_CATALOGO =
        "https://mastermartini.cl/wp-content/uploads/2023/07/Panaderia-Pasteleria-Catalogo.pdf"

    const val WHATSAPP_VENTAS = ""
    const val TELEFONO_VENTAS = ""
    const val CORREO_VENTAS = "ventas@example.com"

    const val PRECIO_PLAN_PRO = 9990

    const val URL_VIDEO_MASTERCLASS =
        "https://res.cloudinary.com/t5y3rddt/video/upload/v1795651333/6605708-hd_1920_1080_25fps.mp4"

    // Miniatura del mismo video: Cloudinary entrega un cuadro del video si se cambia .mp4 por .jpg
    const val URL_MINIATURA_MASTERCLASS =
        "https://res.cloudinary.com/t5y3rddt/video/upload/v1795651333/6605708-hd_1920_1080_25fps.jpg"

    // Videos de recetas en Cloudinary (nube ohimrm8m)
    const val URL_VIDEO_ARROZ_CON_LECHE =
        "https://res.cloudinary.com/ohimrm8m/video/upload/v1795782169/video1.mp4"
    const val URL_VIDEO_FETUCCINI_SETAS =
        "https://res.cloudinary.com/ohimrm8m/video/upload/v1795782172/video2.mp4"
    const val URL_VIDEO_HELADO_BERRIES =
        "https://res.cloudinary.com/ohimrm8m/video/upload/v1795782184/video3.mp4"
    const val URL_VIDEO_TORTA_CHOCOLATE_AVELLANA =
        "https://res.cloudinary.com/ohimrm8m/video/upload/v1795782186/video4.mp4"
    const val URL_VIDEO_HELADO_AVELLANA =
        "https://res.cloudinary.com/ohimrm8m/video/upload/v1795782189/video5.mp4"

    // Imágenes temáticas en Cloudinary para recetas, cursos y productos
    const val URL_IMG_CHOCOLATERIA =
        "https://res.cloudinary.com/ohimrm8m/image/upload/v1795741497/dolce.jpg"
    const val URL_IMG_PASTELERIA =
        "https://res.cloudinary.com/ohimrm8m/image/upload/v1795741259/images.jpg"
    const val URL_IMG_PANADERIA =
        "https://res.cloudinary.com/ohimrm8m/image/upload/v1795741459/burro-e1673875052863.webp"

    const val URL_IMG_PROD_CARAVELLA_1 =
        "https://res.cloudinary.com/ohimrm8m/image/upload/v1795741738/D_NQ_NP_863526-MLA118020741059_092026-O-crema-de-avellanas-y-cacao-caravella-master-martini-5kg.webp"
    const val URL_IMG_PROD_CARAVELLA_2 =
        "https://res.cloudinary.com/ohimrm8m/image/upload/v1795741580/D_NQ_NP_672333-MLA116515403460_092026-O-crema-de-avellanas-y-cacao-caravella-master-martini-5kg.webp"
    const val URL_IMG_PROD_CREMAS_OTROS =
        "https://res.cloudinary.com/ohimrm8m/image/upload/v1795741036/D_NQ_NP_811160-MLA116053218117_082026-O.webp"
}
