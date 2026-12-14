package com.tes.app.core.domain.model

import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    @Test
    fun buildsEncodedUrlsForAllSupportedEngines() {
        val query = "teoria del estado"
        assertTrue(
            SearchEngine.GOOGLE_SCHOLAR.buildSearchUrl(query)
                .startsWith("https://scholar.google.com/scholar?q=teoria+del+estado")
        )
        assertTrue(
            SearchEngine.WIKIPEDIA.buildSearchUrl(query)
                .startsWith("https://es.wikipedia.org/w/index.php?search=teoria+del+estado")
        )
        assertTrue(
            SearchEngine.SCIELO.buildSearchUrl(query)
                .startsWith("https://search.scielo.org/?q=teoria+del+estado")
        )
        assertTrue(
            SearchEngine.JSTOR.buildSearchUrl(query)
                .startsWith("https://www.jstor.org/action/doBasicSearch?Query=teoria+del+estado")
        )
        assertTrue(
            SearchEngine.WEB.buildSearchUrl(query)
                .startsWith("https://duckduckgo.com/?q=teoria+del+estado")
        )
    }
}
