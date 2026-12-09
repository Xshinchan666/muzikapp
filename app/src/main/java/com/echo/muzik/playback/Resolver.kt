package com.echo.muzik.playback
import com.echo.muzik.extensions.InnerTubeExt
import com.echo.muzik.innertube.InnerTube
class Resolver(private val it: InnerTube, private val ext: InnerTubeExt) {
    fun resolve(url: String) = ext.resolve(it.getVideoId(url))
}
