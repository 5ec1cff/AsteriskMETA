package features.mihomo

import engine.mihomo.runtime.MihomoProxyGroup
import engine.mihomo.runtime.MihomoProxyNodeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MihomoProxyGroupReferenceTest {
    private val target = MihomoProxyGroup(name = "Nested", type = "Selector")

    @Test fun topLevelGroupCanBeOpened() {
        assertEquals(target, referencedMihomoProxyGroup(MihomoProxyNodeId("Nested"), listOf(target)))
    }

    @Test fun providerNodeWithSameNameDoesNotOpenGroup() {
        assertNull(referencedMihomoProxyGroup(MihomoProxyNodeId("Nested", providerName = "Subscription"), listOf(target)))
    }

    @Test fun unresolvedNodeWithSameNameDoesNotOpenGroup() {
        assertNull(referencedMihomoProxyGroup(MihomoProxyNodeId("Nested", fallbackGroupName = "Parent"), listOf(target)))
    }

    @Test fun hiddenOrFilteredGroupsCannotBeOpened() {
        assertNull(referencedMihomoProxyGroup(MihomoProxyNodeId("Nested"), listOf(target.copy(hidden = true))))
        assertNull(referencedMihomoProxyGroup(MihomoProxyNodeId("Nested"), emptyList()))
    }

    @Test fun ordinaryNodeDoesNotOpenAnyGroup() {
        assertNull(referencedMihomoProxyGroup(MihomoProxyNodeId("Server"), listOf(target)))
    }
}
