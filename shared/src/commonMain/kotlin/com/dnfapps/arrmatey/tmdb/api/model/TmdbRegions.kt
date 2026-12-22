package com.dnfapps.arrmatey.tmdb.api.model

data class TmdbRegionItem(
    val code: String,
    val name: String,
)

object TmdbRegions {
    val defaultList = listOf(
        TmdbRegionItem("US", "United States (US)"),
        TmdbRegionItem("CA", "Canada (CA)"),
        TmdbRegionItem("GB", "United Kingdom (GB)"),
        TmdbRegionItem("AU", "Australia (AU)"),
        TmdbRegionItem("DE", "Germany (DE)"),
        TmdbRegionItem("FR", "France (FR)"),
        TmdbRegionItem("IT", "Italy (IT)"),
        TmdbRegionItem("ES", "Spain (ES)"),
        TmdbRegionItem("NL", "Netherlands (NL)"),
        TmdbRegionItem("SE", "Sweden (SE)"),
        TmdbRegionItem("NO", "Norway (NO)"),
        TmdbRegionItem("DK", "Denmark (DK)"),
        TmdbRegionItem("FI", "Finland (FI)"),
        TmdbRegionItem("BR", "Brazil (BR)"),
        TmdbRegionItem("MX", "Mexico (MX)"),
        TmdbRegionItem("JP", "Japan (JP)"),
        TmdbRegionItem("KR", "South Korea (KR)"),
        TmdbRegionItem("IN", "India (IN)"),
        TmdbRegionItem("NZ", "New Zealand (NZ)"),
        TmdbRegionItem("IE", "Ireland (IE)"),
    )
}
