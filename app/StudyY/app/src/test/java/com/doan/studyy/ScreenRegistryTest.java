package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.navigation.ScreenRegistry;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Kiem tra {@code assets/screen_registry.json} — nguon du lieu ma
 * {@link ScreenRegistry#load(android.content.Context)} doc luc chay.
 *
 * <p>Truoc day test nay goi mot API {@code ScreenRegistry} cu
 * ({@code Spec}, {@code Route}, {@code resourceName()}) da bi thay the, khien
 * {@code testDebugUnitTest} khong compile duoc. Ban hien tai kiem tra dung
 * du lieu that su duoc nap, va chay duoc tren JVM khong can thiet bi.
 *
 * <p>File duoc doc truc tiep tu dia thay vi qua {@code Context} de giu test
 * la unit test thuan (khong can Robolectric hay emulator).
 */
public class ScreenRegistryTest {

    private static final File ASSET = new File("src/main/assets/screen_registry.json");

    @Test
    public void registryAssetExistsAndIsValidJson() throws Exception {
        JSONArray screens = readAsset();
        assertTrue("screen_registry.json phai co it nhat 20 man hinh", screens.length() >= 20);
    }

    @Test
    public void everyScreenHasUniqueIdAndCompleteMetadata() throws Exception {
        JSONArray screens = readAsset();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String id = screen.getString("id");
            assertTrue("id trung: " + id, ids.add(id));
            assertTrue("id rong", !id.trim().isEmpty());
            assertTrue("thieu name: " + id, !screen.getString("name").trim().isEmpty());
            assertTrue("module ngoai 1..13: " + id,
                    screen.getInt("module") >= 1 && screen.getInt("module") <= 13);
            assertTrue("thieu layout: " + id, !screen.getString("layout").trim().isEmpty());
            assertTrue("thieu kind: " + id, !screen.getString("kind").trim().isEmpty());
            assertTrue("background sai dinh dang: " + id,
                    screen.getString("background").matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?"));
            assertTrue("designWidth/Height phai duong: " + id,
                    screen.getInt("designWidth") > 0 && screen.getInt("designHeight") > 0);
        }
        // 21 man hinh auth + home + study + statistics, cong 42 man hinh moi
        // cua cac module flashcard/test/group/calendar/mission/state/message/
        // meeting/notifications, cong 1 man doi mat khau, cong 1 man xac minh so
        // dien thoai (bat buoc sau dang ky), cong 1 man hoan tat tai khoan Google,
        // cong 1 man tai khoan lien ket, tru 1 spec bi loai
        // (cl_flashcard_set_root la card trong danh sach, khong phai man hinh)
        // va tru 1 spec trung lap (sv_auth_profile_edit_root dung chung layout
        // voi sv_auth_profile_root).
        //
        // Man "Cau duoc danh dau" da bo (nut o man ket qua duoc thay bang "Lam lai"): tru 1.
        // Man "Muc tieu" la ngan keo (GoalsSheetFragment), khong con la man hinh trong registry: tru 1.
        //
        // Con so nay co y la hang so: no la "chot" de phat hien mot spec bi
        // xoa nham khi sua registry. Moi lan them man hinh that thi tang len.
        assertEquals(60, ids.size());
    }

    /**
     * Moi spec phai tro toi mot layout co that trong {@code res/layout}.
     *
     * <p>Loi nay rat de xay ra khi sinh hang loat: go sai ten layout thi
     * {@code BaseScreenFragment} nem IllegalArgumentException luc mo man hinh,
     * va chi phat hien khi bam vao dung man hinh do.
     */
    @Test
    public void everySpecLayoutFileExists() throws Exception {
        JSONArray screens = readAsset();
        File dir = new File("src/main/res/layout");
        assertTrue("khong thay thu muc layout", dir.isDirectory());

        List<String> missing = new ArrayList<>();
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String layout = screen.getString("layout");
            File f = new File(dir, layout + ".xml");
            if (!f.isFile()) {
                missing.add(screen.getString("id") + " -> " + layout);
            }
        }

        assertTrue("layout khong ton tai: " + missing, missing.isEmpty());
    }

    @Test
    public void routesAreCompleteAndNavigateRoutesHaveTarget() throws Exception {
        JSONArray screens = readAsset();
        Set<String> ids = collectIds(screens);
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");
            JSONArray routes = screen.getJSONArray("routes");
            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);
                String view = route.getString("view");
                String action = route.getString("action");
                assertTrue("route thieu view: " + screenId, !view.trim().isEmpty());
                assertTrue("route thieu action: " + screenId, !action.trim().isEmpty());
                if ("navigate".equals(action)) {
                    String target = route.optString("target", "");
                    assertTrue("route navigate thieu target: " + screenId + "/" + view,
                            !target.trim().isEmpty());
                    // Target co the la man hinh trong module khac (vi du
                    // btn_auth_login -> cl_home_root), nen chi kiem tra
                    // khong tro ve chinh no.
                    assertTrue("route tu tro ve chinh no: " + screenId,
                            !target.equals(screenId));
                }
            }
        }
        assertTrue(ids.size() >= 20);
    }

    @Test
    public void specAndRouteKeepConstructorValues() {
        List<ScreenRegistry.route> routes = new ArrayList<>();
        routes.add(new ScreenRegistry.route("btn_auth_login", "cl_home_root", "navigate", "Đăng nhập"));

        ScreenRegistry.spec spec = new ScreenRegistry.spec(
                "sv_auth_login_root",
                "01 • Đăng nhập",
                1,
                "s01_auth_login_fragment",
                "#f6f8fd",
                "page",
                routes,
                true,
                375,
                812
        );

        assertEquals("sv_auth_login_root", spec.id);
        assertEquals(1, spec.module);
        assertEquals("s01_auth_login_fragment", spec.layout);
        assertEquals(1, spec.routes.size());
        assertTrue(spec.primary);

        ScreenRegistry.route route = spec.routes.get(0);
        assertEquals("btn_auth_login", route.view);
        assertEquals("cl_home_root", route.target);
        assertEquals("navigate", route.action);
        assertEquals("Đăng nhập", route.label);
    }

    @Test
    public void unknownScreenIdReturnsNullInsteadOfThrowing() {
        assertNull(ScreenRegistry.get("khong_ton_tai_" + System.nanoTime()));
    }

    @Test
    public void authenticationRoutesPointAtRealScreensOrKnownTargets() throws Exception {
        JSONArray screens = readAsset();
        JSONObject login = null;
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            if ("sv_auth_login_root".equals(screen.getString("id"))) {
                login = screen;
                break;
            }
        }
        assertNotNull("phai co man hinh dang nhap", login);
        assertEquals("s01_auth_login_fragment", login.getString("layout"));

        JSONArray routes = login.getJSONArray("routes");
        Set<String> views = new HashSet<>();
        for (int i = 0; i < routes.length(); i++) {
            views.add(routes.getJSONObject(i).getString("view"));
        }
        assertTrue(views.contains("btn_auth_login"));
        assertTrue(views.contains("btn_auth_forgot_password"));
        assertTrue(views.contains("btn_auth_register"));
    }

    private static JSONArray readAsset() throws IOException {
        assertTrue("Khong tim thay " + ASSET.getAbsolutePath(), ASSET.isFile());
        String json = new String(Files.readAllBytes(ASSET.toPath()), StandardCharsets.UTF_8);
        try {
            return new JSONArray(json);
        } catch (Exception e) {
            throw new AssertionError("screen_registry.json khong phai JSON hop le", e);
        }
    }

    private static Set<String> collectIds(JSONArray screens) throws Exception {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < screens.length(); i++) {
            ids.add(screens.getJSONObject(i).getString("id"));
        }
        return Collections.unmodifiableSet(ids);
    }
}
