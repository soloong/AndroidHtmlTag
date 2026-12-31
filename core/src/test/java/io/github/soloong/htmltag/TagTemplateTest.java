package io.github.soloong.htmltag;

import org.junit.Test;

import static org.junit.Assert.*;

public class TagTemplateTest {
    @Test public void nestedStylesRestoreParentAndPreserveUtf16Offsets() {
        TagTemplate template = new TagTemplate().register("status", (style, attrs) ->
                style.color = Integer.valueOf(attrs.get("value")));
        TagTemplate.Document doc = template.parse("📦<status value='3'>已<b>发</b>货</status>!");
        assertEquals("📦已发货!", doc.text);
        assertEquals(5, doc.runs.size());
        assertEquals(2, doc.runs.get(1).start);
        assertEquals(Integer.valueOf(3), doc.runs.get(2).color);
        assertTrue(doc.runs.get(2).bold);
        assertFalse(doc.runs.get(3).bold);
        assertNull(doc.runs.get(4).color);
    }

    @Test public void actionsAreScopedAndAltIsPreserved() {
        TagTemplate.Document doc = new TagTemplate().parse(
                "<action id='a'><img src='box' alt='Parcel'/></action><br/>" +
                "<unknown>A &amp; B</unknown><action id='b'>详情</action>");
        assertEquals("Parcel\nA & B详情", doc.text);
        assertEquals("box", doc.runs.get(0).image);
        assertEquals("a", doc.runs.get(0).action);
        assertNull(doc.runs.get(2).action);
        assertEquals("b", doc.runs.get(3).action);
        assertEquals(doc.text.length(), doc.runs.get(3).end);
    }

    @Test public void invalidInputCannotLeakStateIntoNextParse() {
        TagTemplate template = new TagTemplate();
        assertThrows(IllegalArgumentException.class, () -> template.parse("<b>unfinished"));
        assertThrows(IllegalArgumentException.class, () ->
                template.parse("<!DOCTYPE root [<!ENTITY x 'bad'>]>&x;"));
        assertFalse(template.parse("plain").runs.get(0).bold);
        assertTrue(template.parse("").runs.isEmpty());
    }
}
