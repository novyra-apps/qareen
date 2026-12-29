package app.novyra.tawam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders every screen to a PNG so the layout and the look can be inspected without a phone. */
public class Shots {

    static final int W = 1080, H = 2340;
    static String dir = "out/shots";

    public static void main(String[] args) throws Exception {
        Ver.loadFromManifest("app/AndroidManifest.xml");
        if (args.length > 0) dir = args[0];
        new File(dir).mkdirs();

        App app = new App();
        app.layout(W, H);

        shot(app, "01-home-fresh");

        // a player part-way through: world 1 finished, level 12 next
        for (int i = 0; i < 11; i++) app.prog.markCleared(i);
        for (int i = 0; i < 11; i++) {
            app.prog.set(i, Missions.SHARDS);
            if (i % 2 == 0) app.prog.set(i, Missions.NODEATH);
            if (i % 3 != 0) app.prog.set(i, Missions.TIME);
            app.prog.best[i] = 14f + i * 0.7f;
            app.prog.shards[i] = 3;
        }
        app.prog.challengeStreak = 4;
        for (int i = 0; i < 5; i++) app.prog.markCrown(10 + i * 2);   // hard paths taken on a few levels
        app.prog.skin = 2;
        app.prog.lastLevel = 11;
        app.ui.world = 1;
        app.ui.level = 11;
        rebuild(app);
        shot(app, "02-home-progress");

        app.ui.screen = Ui.MAP;
        app.ui.world = 1;
        rebuild(app);
        shot(app, "03-map");

        app.ui.screen = Ui.MAP;
        app.openInfo(11);
        rebuild(app);
        shot(app, "04-info");

        // play: level 12 part way up
        app.startLevel(11);
        app.sim.u = 0.32f; app.sim.tu = 0.32f; app.sim.v = 1.55f; app.sim.tv = 1.55f;
        app.sim.camV = 1.00f;          // as the camera would sit with the pair at this height
        app.sim.time = 9.4f;
        app.sim.hasKey = true;
        app.sim.shardMask = 1; app.sim.runShards = 1;
        for (int i = 0; i < 10; i++) app.fx.push(app.sim.u, app.sim.v - i * 0.01f);
        rebuild(app);
        shot(app, "05-play");

        app.ui.overlay = Ui.OV_PAUSE;
        rebuild(app);
        shot(app, "06-pause");

        // result: two of three missions
        app.ui.overlay = Ui.OV_NONE;
        app.startLevel(11);
        app.sim.time = 17.2f; app.sim.runShards = 3; app.sim.deaths = 1;
        app.missionNow[0] = true; app.missionNow[1] = true; app.missionNow[2] = false;
        app.clearTime = 17.2f; app.clearShards = 3; app.clearDeaths = 1;
        app.clearAnim = 1f; app.newBest = true;
        app.prog.best[11] = 17.2f;
        app.ui.overlay = Ui.OV_CLEAR;
        rebuild(app);
        shot(app, "07-clear");

        // a real death: the level holds, the twins are gone, the retry pill is the only way on
        app.ui.overlay = Ui.OV_NONE;
        app.startLevel(11);
        app.sim.time = 4.8f;
        float wallV = firstOf(Levels.ALL[11], 0);
        app.sim.v = wallV; app.sim.tv = wallV;
        app.sim.u = 0f; app.sim.tu = 0f;
        app.sim.camV = Math.max(0f, Math.min(Levels.LVH - 1f, wallV - 0.55f));
        for (int i = 0; i < 10 && app.sim.state != Sim.DIE; i++) app.update(1f / 60f);
        app.retryT = 0.4f;
        rebuild(app);
        shot(app, "08-retry");

        // sparks from a clean pass, and the veil that carries a level change
        app.retryShown = false;
        app.startLevel(11);
        app.sim.u = 0.30f; app.sim.tu = 0.30f; app.sim.v = 1.62f; app.sim.tv = 1.62f;
        app.sim.camV = 1.07f; app.sim.time = 9.4f;
        float px = W * 0.5f + app.sim.u * app.sim.halfW, py = app.sim.yOf(app.sim.v);
        app.fx.burst(px, py, 0xFFFFFFFF, 6, 0.26f, W);
        app.fx.burst(W * 0.5f - app.sim.u * app.sim.halfW, py, 0xFFFFFFFF, 6, 0.26f, W);
        app.fx.update(0.13f);
        rebuild(app);
        shot(app, "16-near-miss");

        app.veil = 0.62f;
        shot(app, "17-transition");
        app.veil = 0f;
        app.fx.reset();

        // a new mechanic, with the one line it gets the first time it appears
        app.ui.overlay = Ui.OV_NONE;
        app.startLevel(6);                 // level 7: the door starts moving
        app.sim.time = 1.9f;
        app.sim.u = app.sim.doorU() - 0.06f; app.sim.tu = app.sim.u;
        app.sim.v = 2.55f; app.sim.tv = 2.55f; app.sim.camV = 2.0f;
        rebuild(app);
        shot(app, "18-mechanic-door");

        app.startLevel(11);                // level 12: a wall appears across the lane
        app.sim.time = 3.2f;               // solid phase
        app.sim.u = 0.42f; app.sim.tu = 0.42f; app.sim.v = 1.50f; app.sim.tv = 1.50f;
        app.sim.camV = 0.95f;
        app.sim.wallSolid = true;          // otherwise the still is taken mid-warning
        app.tip = Mechanic.line(Mechanic.WALL);
        app.tipT = 4.4f;
        rebuild(app);
        shot(app, "19-mechanic-wall");

        app.ui.screen = Ui.CHAL;
        app.ui.overlay = Ui.OV_NONE;
        app.prog.challengeStreak = 4;
        app.prog.lastChallengeDay = (int) (Challenge.today() - 1);
        rebuild(app);
        shot(app, "09-challenges");

        // cosmetics: what the stars and the crowns buy
        for (int i = 0; i < 8; i++) app.prog.markCrown(i * 2);
        app.prog.skin = 2;
        app.ui.screen = Ui.SKIN;
        app.ui.overlay = Ui.OV_NONE;
        rebuild(app);
        shot(app, "20-cosmetics");

        app.ui.screen = Ui.SET;
        rebuild(app);
        shot(app, "10-settings");

        app.ui.screen = Ui.HELP;
        rebuild(app);
        shot(app, "11-help");

        app.ui.screen = Ui.PLAY;
        app.sim.setLevel(19);
        app.sim.time = 26f;
        app.ui.overlay = Ui.OV_WORLD;
        rebuild(app);
        shot(app, "12-world");

        for (int i = 0; i < 50; i++) app.prog.markCleared(i);
        app.ui.overlay = Ui.OV_END;
        rebuild(app);
        shot(app, "13-end");

        app.ui.overlay = Ui.OV_RESET;
        app.ui.screen = Ui.SET;
        rebuild(app);
        shot(app, "14-reset");

        // a challenge result that failed the goal
        Challenge.C c = app.daily()[1];
        app.ch = c;
        app.challengeMode = true;
        app.startLevel(c.level);
        app.clearTime = 33f; app.clearShards = 1; app.challengeWon = false;
        app.ui.overlay = Ui.OV_CLEAR;
        rebuild(app);
        shot(app, "15-challenge-fail");

        // every hazard kind, so each one can be judged on its own
        app.challengeMode = false;
        app.ch = null;
        app.ui.screen = Ui.PLAY;
        app.startLevel(3);                 // level 4: the gold barrier that wants the key
        app.sim.time = 3.0f;
        Levels.Lv lv4 = Levels.ALL[3];
        app.sim.u = 0.0f; app.sim.tu = 0.0f;
        app.sim.v = lv4.keyV + 0.30f; app.sim.tv = app.sim.v;
        app.sim.camV = Math.max(0f, Math.min(Levels.LVH - 1f, app.sim.v - 0.55f));
        app.tip = null; app.tipT = 0f;
        rebuild(app);
        shot(app, "24-obstacle-key");

        // the first-time line a hazard kind gets, over the field where it shows up
        app.prog.mechSeen = 0x3ffffff;      // mechanics already introduced; the hazard is the news
        app.prog.obsSeen = 0;               // and this is the first time the barrier shows up
        app.startLevel(3);                  // level 4: first gold barrier
        app.sim.time = 3.0f;
        app.sim.u = 0.0f; app.sim.tu = 0.0f;
        app.sim.v = lv4.keyV + 0.30f; app.sim.tv = app.sim.v;
        app.sim.camV = Math.max(0f, Math.min(Levels.LVH - 1f, app.sim.v - 0.55f));
        app.tipT = 4.4f;
        rebuild(app);
        shot(app, "29-tip-hazard");

        app.startLevel(20);                // level 21: gates that open and close
        app.sim.time = 2.2f;
        app.sim.u = 0.30f; app.sim.tu = 0.30f;
        app.sim.v = firstOf(Levels.ALL[20], 3) + 0.30f; app.sim.tv = app.sim.v;
        app.sim.camV = Math.max(0f, Math.min(Levels.LVH - 1f, app.sim.v - 0.55f));
        rebuild(app);
        shot(app, "25-obstacle-blink");

        app.startLevel(30);                // level 31: blades that turn
        app.sim.time = 2.6f;
        app.sim.u = 0.18f; app.sim.tu = 0.18f;
        app.sim.v = firstOf(Levels.ALL[30], 4) + 0.30f; app.sim.tv = app.sim.v;
        app.sim.camV = Math.max(0f, Math.min(Levels.LVH - 1f, app.sim.v - 0.55f));
        rebuild(app);
        shot(app, "26-obstacle-spin");

        app.startLevel(10);                // level 11: the wall that appears, first warning
        app.sim.u = 0.34f; app.sim.tu = 0.34f;
        app.sim.v = app.sim.wallV() + 0.42f; app.sim.tv = app.sim.v;
        app.sim.camV = Math.max(0f, Math.min(Levels.LVH - 1f, app.sim.v - 0.55f));
        app.sim.time = 2.10f;              // mid-warning: the signs are lit, the lane is still open
        app.sim.wallSolid = false;
        rebuild(app);
        shot(app, "27-wall-warning");
        app.sim.time = 2.95f;              // closed
        app.sim.wallSolid = true;
        rebuild(app);
        shot(app, "28-wall-closed");

        // the sheet animation, caught mid-slide on the way in and on the way out
        app.ui.overlay = Ui.OV_CLEAR;
        app.overlayT = 0.07f;
        rebuild(app);
        shot(app, "21-sheet-opening");

        app.ui.overlay = Ui.OV_NONE;
        app.overlayOut = Ui.OV_CLEAR;
        app.outT = 0.09f;
        rebuild(app);
        shot(app, "22-sheet-closing");
        app.overlayOut = Ui.OV_NONE;
        app.overlayT = 1f;

        // settings on entry: the content is still sliding up
        app.ui.screen = Ui.SET;
        rebuild(app);
        app.screenT = 0.07f;
        shot(app, "23-settings-entry");
        app.screenT = 1f;

        System.out.println("wrote " + dir);
    }

    /** The height of the first obstacle of a kind in this level, so a still can be framed on it. */
    static float firstOf(Levels.Lv lv, int kind) {
        for (Levels.Ob[] arr : new Levels.Ob[][]{lv.a, lv.b})
            for (Levels.Ob o : arr) if (o.kind == kind) return o.v;
        return 1f;
    }

    /** Relayout and drop the transition veil, so a still shows the settled screen. */
    static void rebuild(App app) { app.rebuild(); app.veil = 0f; app.screenT = 1f; }

    static void shot(App app, String name) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Renderer.draw(new DesktopGfx(g), app);
        g.dispose();
        ImageIO.write(img, "png", new File(dir + "/" + name + ".png"));
        System.out.println("  " + name);
    }
}
