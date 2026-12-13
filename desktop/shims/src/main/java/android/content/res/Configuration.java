package android.content.res;

import android.os.LocaleList;
import java.util.Locale;

/**
 * Windows-заглушка android.content.res.Configuration. На Java, как и оригинал: Kotlin-код
 * обращается и к полям ({@code config.locales}), и к сеттерам ({@code config.setLocales(...)}).
 * Окно ПК — «обычное» устройство (не TV), тёмная тема.
 */
public class Configuration {
    public static final int UI_MODE_TYPE_MASK = 0x0f;
    public static final int UI_MODE_TYPE_UNDEFINED = 0x00;
    public static final int UI_MODE_TYPE_NORMAL = 0x01;
    public static final int UI_MODE_TYPE_DESK = 0x02;
    public static final int UI_MODE_TYPE_CAR = 0x03;
    public static final int UI_MODE_TYPE_TELEVISION = 0x04;
    public static final int UI_MODE_NIGHT_MASK = 0x30;
    public static final int UI_MODE_NIGHT_NO = 0x10;
    public static final int UI_MODE_NIGHT_YES = 0x20;
    public static final int ORIENTATION_UNDEFINED = 0;
    public static final int ORIENTATION_PORTRAIT = 1;
    public static final int ORIENTATION_LANDSCAPE = 2;

    public int screenWidthDp = 1280;
    public int screenHeightDp = 800;
    public int smallestScreenWidthDp = 800;
    public int uiMode = UI_MODE_TYPE_NORMAL | UI_MODE_NIGHT_YES;
    public int orientation = ORIENTATION_LANDSCAPE;
    public int densityDpi = 160;
    public float fontScale = 1f;
    /** @deprecated Android API; используйте {@link #getLocales()}. */
    @Deprecated
    public Locale locale = Locale.getDefault();
    private LocaleList locales = new LocaleList(Locale.getDefault());

    public Configuration() {
    }

    public Configuration(int screenWidthDp, int screenHeightDp) {
        this.screenWidthDp = screenWidthDp;
        this.screenHeightDp = screenHeightDp;
        this.smallestScreenWidthDp = Math.min(screenWidthDp, screenHeightDp);
        this.orientation = screenWidthDp >= screenHeightDp ? ORIENTATION_LANDSCAPE : ORIENTATION_PORTRAIT;
    }

    public Configuration(Configuration other) {
        setTo(other);
    }

    public void setTo(Configuration other) {
        screenWidthDp = other.screenWidthDp;
        screenHeightDp = other.screenHeightDp;
        smallestScreenWidthDp = other.smallestScreenWidthDp;
        uiMode = other.uiMode;
        orientation = other.orientation;
        densityDpi = other.densityDpi;
        fontScale = other.fontScale;
        locale = other.locale;
        locales = other.locales;
    }

    public LocaleList getLocales() {
        return locales;
    }

    public void setLocales(LocaleList list) {
        locales = list != null ? list : new LocaleList(Locale.getDefault());
        locale = locales.get(0);
    }

    public void setLocale(Locale value) {
        setLocales(new LocaleList(value != null ? value : Locale.getDefault()));
    }
}
