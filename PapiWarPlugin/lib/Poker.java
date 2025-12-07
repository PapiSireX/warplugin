package com.eu.habbo.plugin.papi;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.commands.CommandHandler;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.plugin.EventHandler;
import com.eu.habbo.plugin.EventListener;
import com.eu.habbo.plugin.HabboPlugin;
import com.eu.habbo.plugin.events.emulator.EmulatorLoadedEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import com.eu.habbo.plugin.papi.commands.PokerCommand;
import java.sql.SQLException;
import java.sql.Statement;

public class Poker extends HabboPlugin implements EventListener {
   public static Poker INSTANCE = null;

   public void onEnable() {
      INSTANCE = this;
      Emulator.getPluginManager().registerEvents(this, this);
      if (Emulator.isReady) {
         this.checkDatabase();
      }

      Emulator.getLogging().logStart("[PapiPoker] Started Papi Poker Plugin!");
   }

   public void onDisable() {
      Emulator.getLogging().logShutdownLine("[PapiPoker] Stopped Papi Poker Plugin!");
   }

   @EventHandler
   public static void onEmulatorLoaded(EmulatorLoadedEvent event) {
      INSTANCE.checkDatabase();
   }

   public boolean hasPermission(Habbo habbo, String s) {
      return false;
   }

   private void checkDatabase() {
      boolean reloadPermissions = false;

      try (
              Connection connection = Emulator.getDatabase().getDataSource().getConnection();
              Statement statement = connection.createStatement();
      ) {
         statement.execute("ALTER TABLE  `emulator_texts` CHANGE  `value`  `value` VARCHAR( 4096 ) CHARACTER SET latin1 COLLATE latin1_swedish_ci NOT NULL");
      } catch (SQLException var34) {
      }
      Emulator.getTexts().register("commands.description.cmd_poker", ":poker");
      Emulator.getTexts().register("dice.cmd_poker.keys", "poker");
      Emulator.getTexts().register("dice.cmd_poker.not_enough_dice", "You need 5 dice to play poker!");
      reloadPermissions = this.registerPermission("cmd_poker", "'0', '1', '2'", "1", reloadPermissions);
      if (reloadPermissions) {
         Emulator.getGameEnvironment().getPermissionsManager().reload();
      }
      CommandHandler.addCommand(new PokerCommand("cmd_poker", Emulator.getTexts().getValue("dice.cmd_poker.keys").split(";")));
   }

   private boolean registerPermission(String name, String options, String defaultValue, boolean defaultReturn) {
      try (
              Connection connection = Emulator.getDatabase().getDataSource().getConnection();
              PreparedStatement statement = connection.prepareStatement(
                      "ALTER TABLE  `permissions` ADD  `" + name + "` ENUM(  " + options + " ) NOT NULL DEFAULT  '" + defaultValue + "'"
              );
      ) {
         statement.execute();
         return true;
      } catch (SQLException var38) {
         return defaultReturn;
      }
   }

   public static void main(String[] args) {
      System.out.println("Don't run this seperately");
   }
}