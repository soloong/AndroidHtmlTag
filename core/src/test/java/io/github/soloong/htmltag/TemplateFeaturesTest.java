package io.github.soloong.htmltag;

import org.junit.Test;
import static org.junit.Assert.*;
import static io.github.soloong.htmltag.TagTemplate.Mode.*;

public class TemplateFeaturesTest {
    @Test public void repairOnlyWhenRequested() {
        TagTemplate t = new TagTemplate().cacheSize(4);
        String loose = "A & B<br><img src='a>b' alt='C'><b>OK";
        TagTemplate.Document doc = t.parse(loose, LENIENT);
        assertEquals("A & B\nCOK", doc.text);
        assertTrue(doc.runs.get(3).bold);
        assertThrows(IllegalArgumentException.class, () -> t.parse(loose));
        String broken = "<action id='x'>a</b>";
        TagTemplate.Document fallback = t.parse(broken, LENIENT);
        assertEquals(broken, fallback.text);
        assertNull(fallback.runs.get(0).action);
    }

    @Test public void boundedCacheAndRuleChanges() {
        TagTemplate t = new TagTemplate().cacheSize(2);
        TagTemplate.Document first = t.parse("<x>A</x>");
        TagTemplate.Document second = t.parse("B");
        assertSame(first, t.parse("<x>A</x>"));
        t.parse("C");
        assertNotSame(second, t.parse("B"));
        t.register("x", (style, attrs) -> style.bold = true);
        assertTrue(t.parse("<x>A</x>").runs.get(0).bold);
        assertFalse(first.runs.get(0).bold);
        TagTemplate.Document current = t.parse("B");
        t.clearCache();
        assertNotSame(current, t.parse("B"));
    }

    @Test public void immutableComponentsAndImages() {
        TagTemplate t = new TagTemplate().registerInline("vip");
        TagTemplate.Document doc = t.parse("<vip level='5' alt='VIP'/><img src='a' action='go' align='center'/>");
        assertEquals("vip", doc.runs.get(0).component);
        assertEquals("5", doc.runs.get(0).attributes.get("level"));
        assertThrows(UnsupportedOperationException.class, () -> doc.runs.get(0).attributes.clear());
        assertTrue(doc.runs.get(1).centered);
        assertEquals("go", doc.runs.get(1).action);
    }

    @Test public void sizesAndInvalidAttributes() {
        TagTemplate.Document d = new TagTemplate().parse("<badge color='#00FF00' size='20sp'>" +
            "<del><span size='1.2em' padding='NaN'>A</span></del>B</badge>C");
        TagTemplate.Run r = d.runs.get(0);
        assertTrue(r.strike);
        assertEquals(Integer.valueOf(0xff00ff00), r.color);
        assertEquals(20, r.sizeSp, 0);
        assertEquals(1.2, r.scale, .001);
        assertEquals(5, r.paddingDp, 0);
        assertFalse(d.runs.get(1).strike);
        assertNull(d.runs.get(2).background);
    }

    @Test public void limitsApplyInBothModes() {
        TagTemplate t = new TagTemplate();
        String deep = new String(new char[65]).replace("\0", "<b>");
        for (TagTemplate.Mode mode : TagTemplate.Mode.values()) {
            assertThrows(IllegalArgumentException.class, () -> t.parse(deep, mode));
            assertThrows(IllegalArgumentException.class, () -> t.parse(new String(new char[65537]), mode));
        }
    }
}
