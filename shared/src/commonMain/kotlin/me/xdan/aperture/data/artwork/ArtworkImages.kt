package me.xdan.aperture.data.artwork

import coil3.Image
import coil3.request.ImageRequest

/** accent of an image Coil already decoded, when it is bitmap-backed; null otherwise */
internal expect fun Image.decodedArtworkAccent(): Int?

/** accent of a palette-only request's result, drawn down to the sample size if needed */
internal expect fun Image.sampledArtworkAccent(): Int?

/** ask for a software bitmap whose pixels can be read back (Android hardware bitmaps can't) */
internal expect fun ImageRequest.Builder.readablePixels(): ImageRequest.Builder

/** true when a decoded logo's opaque pixels are overwhelmingly dark */
internal expect fun Image.isVeryDarkLogo(): Boolean
