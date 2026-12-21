package me.finnbueno.firejetplus.passive;

import com.projectkorra.projectkorra.GeneralMethods;
import com.projectkorra.projectkorra.ProjectKorra;
import com.projectkorra.projectkorra.ability.AddonAbility;
import com.projectkorra.projectkorra.ability.PassiveAbility;
import com.projectkorra.projectkorra.configuration.ConfigManager;
import com.projectkorra.projectkorra.util.ChatUtil;
import me.finnbueno.firejetplus.ability.FireJet;
import me.finnbueno.firejetplus.config.ConfigValue;
import me.finnbueno.firejetplus.config.ConfigValueHandler;
import me.finnbueno.firejetplus.util.FireUtil;
import me.finnbueno.firejetplus.util.OverriddenFireAbility;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.permissions.Permission;
import org.bukkit.util.Vector;

/**
 * @author Finn Bon
 */
public class FireCushion extends OverriddenFireAbility implements AddonAbility, PassiveAbility {

	private static final String LOOK_DOWN_MESSAGE_KEY = "projectkorra:look_down_message";
	private static final String DEFAULT_LOOK_DOWN_MESSAGE = "&cYou fail to break your fall with bending. Try looking down as you hit the ground to cushion your fall!";

	private Permission perm;

	@ConfigValue()
	private double damageReduction = 6;
	@ConfigValue()
	private boolean enabled = true;

	/**
	 * This constructor is used to generate config values, do not use
	 */
	private FireCushion() {
		super(null);
	}

	public FireCushion(Player player, EntityDamageEvent event) {
		super(player);
		// Another passive already prevented the damage
		if (event.isCancelled() || !bPlayer.canBendIgnoreBinds(this)) {
			return;
		}
		if (!isLookingDown(player)) {
			sendLookDownMessage(player);
			return;
		}
		ConfigValueHandler.get().setFields(this);
		if (event.getDamage() <= this.damageReduction) {
			event.setCancelled(true);
		} else {
			event.setDamage(event.getDamage() - this.damageReduction);
		}

		playFirebendingSound(getLocation());

		Location center = getLocation().add(0, .1, 0);
		int amount = 75;
		double offset = .2;
		Particle fire = FireUtil.getFireParticle(bPlayer);
		for (int i = 0; i < amount; i++) {
			double xOffset = (Math.random() - .5) * offset;
			double zOffset = (Math.random() - .5) * offset;
			Location loc = center.clone().add(xOffset, 0, zOffset);
			Vector outward = GeneralMethods.getDirection(center, loc);
			outward.normalize().multiply(Math.random() * .1).setY(Math.random() * .05);
			player.getWorld().spawnParticle(fire, loc, 0, outward.getX(), outward.getY(), outward.getZ());
		}
	}

	/**
	 * Mirrors ProjectKorra's shared fall-damage passive rule (PassiveManager#canSoftenFall).
	 * Read straight from the PK config so this addon doesn't depend on a newer PK jar.
	 */
	private static boolean isLookingDown(Player player) {
		if (!ConfigManager.getConfig().getBoolean("Properties.FallDamagePassives.RequireLookingDown", true)) {
			return true;
		}
		return player.getLocation().getPitch() >= ConfigManager.getConfig().getDouble("Properties.FallDamagePassives.MinimumPitch", 60.0);
	}

	/**
	 * Mirrors PassiveManager#sendLookDownMessage. The text comes from ProjectKorra's language.yml, and the
	 * shared metadata key stops players with several elements from getting the message twice per landing.
	 */
	private static void sendLookDownMessage(Player player) {
		long now = System.currentTimeMillis();
		if (player.hasMetadata(LOOK_DOWN_MESSAGE_KEY) && now - player.getMetadata(LOOK_DOWN_MESSAGE_KEY).get(0).asLong() < 500) {
			return;
		}

		String message = ConfigManager.languageConfig.get().getString("Extras.FallDamagePassives.LookDownMessage", DEFAULT_LOOK_DOWN_MESSAGE);
		if (!message.isEmpty()) {
			player.setMetadata(LOOK_DOWN_MESSAGE_KEY, new FixedMetadataValue(ProjectKorra.plugin, now));
			player.sendMessage(ChatUtil.color(message));
		}
	}

	@Override
	public void progress() {

	}

	@Override
	public boolean isSneakAbility() {
		return false;
	}

	@Override
	public boolean isHarmlessAbility() {
		return true;
	}

	@Override
	public long getCooldown() {
		return 0;
	}

	@Override
	public String getName() {
		return "FireCushion";
	}

	@Override
	public Location getLocation() {
		return player.getLocation();
	}

	@Override
	public void load() {
		super.load();
		FireUtil.registerLanguage(this, "By firebending from their feet, firebenders can break their own fall. When you take fall damage, the damage is " +
			"automatically reduced by a few hearts.", null);
		ConfigValueHandler.get().registerDefaultValues(new FireCushion(), null);
	}

	@Override
	public void stop() {
		ConfigValueHandler.get().unregister(this);
	}

	@Override
	public String getAuthor() {
		return FireJet.AUTHOR;
	}

	@Override
	public String getVersion() {
		return FireJet.VERSION;
	}

	@Override
	public boolean isInstantiable() {
		return false;
	}

	@Override
	public boolean isProgressable() {
		return false;
	}
}
