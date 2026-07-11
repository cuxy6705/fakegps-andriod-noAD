package com.example.myapplication.ui

import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.MapTileIndex

// CARTO basemaps: minimal grayscale tiles with roads and light labels only —
// no building fills, landmarks, or terrain clutter. © OpenStreetMap, © CARTO.
private val CARTO_SUBDOMAINS = arrayOf(
    "https://a.basemaps.cartocdn.com/",
    "https://b.basemaps.cartocdn.com/",
    "https://c.basemaps.cartocdn.com/",
    "https://d.basemaps.cartocdn.com/",
)

object MapTileSources {
    val LIGHT: OnlineTileSourceBase = carto("CartoPositron", "light_all")
    val DARK: OnlineTileSourceBase = carto("CartoDarkMatter", "dark_all")

    private fun carto(name: String, style: String): OnlineTileSourceBase {
        return object : XYTileSource(
            name,
            0,
            20,
            256,
            ".png",
            CARTO_SUBDOMAINS,
            "© OpenStreetMap contributors, © CARTO",
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val zoom = MapTileIndex.getZoom(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                return "$baseUrl$style/$zoom/$x/$y$mImageFilenameEnding"
            }
        }
    }
}
