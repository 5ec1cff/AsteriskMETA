package features.mihomo

import engine.mihomo.loadMihomoProfileObject
import engine.mihomo.runtime.MihomoProxiesState
import engine.mihomo.runtime.MihomoProxyGroup
import engine.mihomo.runtime.MihomoProxyNode
import engine.mihomo.runtime.MihomoProxyNodeId
import engine.mihomo.runtime.mihomoProxyGroupSources
import engine.mihomo.runtime.withProviderNodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MihomoProxyGroupTemplatesTest {
    private fun String.groupSources() = requireNotNull(loadMihomoProfileObject()).mihomoProxyGroupSources()

    @Test fun inheritedReferencesNavigateLikeExplicitReferences() {
        val sources = """
            select-template: &select
              type: select
              proxies: [Hong Kong, USA]
            proxy-groups:
              - name: Node Selection
                type: select
                proxies: [Hong Kong, USA]
              - name: Github
                <<: *select
        """.trimIndent().groupSources()
        val countries = listOf("Hong Kong", "USA")
        val groups = listOf("Node Selection", "Github").map { name ->
            MihomoProxyGroup(name, "Selector", all = countries.map(::MihomoProxyNodeId))
        } + countries.map { MihomoProxyGroup(it, "URLTest", all = listOf(MihomoProxyNodeId("Server"))) }
        val snapshot = MihomoProxiesState(
            groups = groups,
            nodes = groups.map { MihomoProxyNode(MihomoProxyNodeId(it.name), it.type) } +
                MihomoProxyNode(MihomoProxyNodeId("Server"), "Direct"),
        ).withProviderNodes(emptyList(), sources)

        snapshot.groups.take(2).forEach { parent ->
            parent.all.forEach { member ->
                assertEquals(MihomoProxyNodeId(member.name), member)
                assertEquals(member.name, referencedMihomoProxyGroup(member, snapshot.groups)?.name)
                assertEquals("URLTest", snapshot.node(member).type)
            }
        }
    }

    @Test fun nestedTemplatesPreserveProviderAndFilterSettings() {
        val source = """
            proxy-providers:
              Airport: {type: inline, payload: []}
            base: &base
              proxies: [Country]
              use: [Airport]
              exclude-type: direct|reject
              empty-fallback: DIRECT
            select-template: &select
              <<: *base
              type: select
              include-all: true
            proxy-groups:
              - name: Parent
                <<: *select
        """.trimIndent().groupSources().getValue("Parent")
        assertEquals(setOf("Country"), source.proxyNames)
        assertEquals(setOf("Airport"), source.providerNames)
        assertEquals(setOf("direct", "reject"), source.excludedTypes)
        assertEquals("DIRECT", source.emptyFallback)
        assertTrue(source.includeAllProxies)
    }

    @Test fun explicitValuesOverrideTemplatesIncludingEmptyLists() {
        val sources = """
            select-template: &select
              proxies: [Inherited]
              use: [Airport]
            proxy-groups:
              - name: Before
                proxies: [Explicit]
                <<: *select
              - name: After
                <<: *select
                proxies: []
                use: []
        """.trimIndent().groupSources()
        assertEquals(setOf("Explicit"), sources.getValue("Before").proxyNames)
        assertTrue(sources.getValue("After").proxyNames.isEmpty())
        assertTrue(sources.getValue("After").providerNames.isEmpty())
    }

    @Test fun firstTemplateWinsWhenMergingMultipleTemplates() {
        val source = """
            first: &first
              proxies: [First]
            second: &second
              proxies: [Second]
              use: [Airport]
            proxy-groups:
              - name: Parent
                <<: [*first, *second]
        """.trimIndent().groupSources().getValue("Parent")
        assertEquals(setOf("First"), source.proxyNames)
        assertEquals(setOf("Airport"), source.providerNames)
    }
}
