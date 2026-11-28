package com.pvpsalt.client.module;

import com.pvpsalt.client.setting.Setting;
import com.pvpsalt.client.util.ItemUtil;
import com.pvpsalt.client.util.Targeting;

/**
 * Swaps to your spear when a target is in spear range but outside melee range,
 * and (optionally) back to your main weapon once the target is close.
 */
public class AutoSpearSwap extends Module {
    private final Setting.Num minRange = add(new Setting.Num("Swap-to-spear min range", 3.0, 1.0, 6.0, 0.1));
    private final Setting.Num maxRange = add(new Setting.Num("Max range", 6.0, 3.0, 12.0, 0.1));
    private final Setting.Num spearSlot = add(new Setting.Num("Spear slot (0=auto)", 0, 0, 9, 1));
    private final Setting.Num weaponSlot = add(new Setting.Num("Weapon slot", 1, 1, 9, 1));
    private final Setting.Bool swapBack = add(new Setting.Bool("Swap back to weapon", true));
    private final Setting.Num delay = add(new Setting.Num("Swap delay (ticks)", 1, 0, 10, 1));
    private int cooldown;
    private boolean swapped;

    public AutoSpearSwap() { super("Auto Spear Swap", "Swaps to a spear at range, back to your weapon up close.", Category.COMBAT); }

    @Override
    public void onDisable() { swapped = false; cooldown = 0; }

    @Override
    public void onTick() {
        if (mc.player == null || mc.screen != null) return;
        if (cooldown > 0) { cooldown--; return; }
        int spear = ItemUtil.resolve(spearSlot, ItemUtil::isSpear);
        if (spear < 0) return;
        int weapon = weaponSlot.i() - 1;
        int cur = ItemUtil.selected();
        var r = Targeting.find(maxRange.value);

        if (r != null && r.dist() >= minRange.value && cur != spear) {
            ItemUtil.select(spear);
            swapped = true;
            cooldown = delay.i();
        } else if (swapBack.value && swapped && cur == spear && (r == null || r.dist() < minRange.value)) {
            ItemUtil.select(weapon);
            swapped = false;
            cooldown = delay.i();
        }
    }
}
