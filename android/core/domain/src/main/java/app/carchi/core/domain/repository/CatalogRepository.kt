package app.carchi.core.domain.repository

import app.carchi.core.domain.model.Catalog

interface CatalogRepository {
    fun getCatalog(): Catalog
}
