package io.github.soloong.androidhtmltag.demo;

import android.text.Html;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class Examples {
    static final String STYLES = "Inline styles";
    static final String CUSTOM = "Custom tags";
    static final String CONTENT = "Real messages";

    static final class Example {
        final String group;
        final String title;
        final String detail;
        final String html;

        Example(String group, String title, String detail, String markup) {
            this.group = group;
            this.title = title;
            this.detail = detail;
            this.html = "<html>" + markup + "</html>";
        }
    }

    static final List<Example> ALL = Collections.unmodifiableList(Arrays.asList(
            new Example(CONTENT, "Pickup code", "Foreground, background and underline on one range.",
                    "Your pickup code is <section style='color:#164E63;background-color:#CFFAFE;"
                            + "text-decoration:underline'>4829</section>."),
            new Example(CUSTOM, "Order status", "A custom status tag maps its state attribute to native spans.",
                    "Order <b>#1082</b> · <status state='ready'> Ready </status>"),
            new Example(CONTENT, "Price drop", "Separate ranges for the previous and current price.",
                    "Weekend deal · <section style='color:#6B7280;text-decoration:line-through'>$49</section>"
                            + " &nbsp; <section style='color:#047857'>$32</section>"),
            new Example(STYLES, "Foreground colors", "Long hex, short hex and a named color.",
                    "<section style='color:#6D28D9'>Violet</section> · "
                            + "<section style='color:#369'>Steel blue</section> · "
                            + "<section style='text-color:teal'>Teal</section>"),
            new Example(STYLES, "Background highlight", "Only the selected words receive a background.",
                    "The venue is <section style='background-color:#FEF3C7;color:#78350F'>Hall B</section>."),
            new Example(STYLES, "Text decoration", "Underline and strike-through can appear on separate runs.",
                    "<section style='text-decoration:underline'>Confirmed</section> · "
                            + "<section style='text-decoration:line-through'>Previous plan</section>"),
            new Example(CUSTOM, "Status palette", "Repeated custom tags choose styles independently.",
                    "<status state='ready'> Ready </status> · <status state='waiting'> Waiting </status> · "
                            + "<status state='failed'> Failed </status>"),
            new Example(CUSTOM, "Default status", "An unrecognized state uses the default badge style.",
                    "Sync result · <status state='unknown'> Unknown </status>"),
            new Example(CONTENT, "Localized pickup", "The Chinese prompt and code can change independently.",
                    "请出示取件码 <section style='color:#7C3AED;background-color:#EDE9FE'>A-4829</section> 领取包裹。"),
            new Example(CONTENT, "Usage quota", "Style the changing value without calculating character offsets.",
                    "Storage used: <section style='color:#4338CA;background-color:#E0E7FF'>76%</section> of 20 GB."),
            new Example(STYLES, "Android HTML and custom tags", "Native bold, italic and line break alongside a custom span.",
                    "<b>Delivery update</b><br><i>Arrives tomorrow</i> · "
                            + "<section style='color:#0F766E'>10:00–12:00</section>"),
            new Example(CONTENT, "Escaped customer text", "Html.escapeHtml keeps customer text literal inside the tag.",
                    "Assigned to <section style='color:#6D28D9'>" + Html.escapeHtml("R&D <North>")
                            + "</section>."),
            new Example(CUSTOM, "Tap an inline image", "The parcel icon is centered vertically with the text.",
                    "Delivery <img src='parcel' alt='Parcel' align='center' action='open-parcel'> Tap the icon."),
            new Example(CUSTOM, "Two clickable images", "Each image reports a different action.",
                    "Parcel <img src='parcel' alt='Parcel' align='center' action='open-parcel'> &nbsp; "
                            + "Info <img src='details' alt='Details' align='center' action='open-details'>"),
            new Example(CUSTOM, "Missing image", "Unavailable images fall back to their alt text.",
                    "Attachment: <img src='unavailable' alt='Delivery photo' action='open-photo'>.")
    ));

    private Examples() {}
}
