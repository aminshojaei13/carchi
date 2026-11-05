package app.carchi.core.data.repository

import android.content.Context
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.repository.CatalogRepository

class CatalogRepositoryImpl(private val context: Context) : CatalogRepository {
    private var cachedCatalog: Catalog? = null

    override fun getCatalog(): Catalog {
        cachedCatalog?.let { return it }
        val text = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        val catalog = Catalog.decode(text)
        cachedCatalog = catalog
        return catalog
    }
}
