package dev.dubhe.anvilcraft.init.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.command.BlueprintCommand;
import dev.dubhe.anvilcraft.command.MultiBlockCommand;
import dev.dubhe.anvilcraft.command.MultiphaseCommand;
import dev.dubhe.anvilcraft.command.NoPowerChallengeCommand;
import dev.dubhe.anvilcraft.command.OverseerCommand;
import dev.dubhe.anvilcraft.command.PowerGridCommand;
import dev.dubhe.anvilcraft.command.StorageCommand;
import dev.dubhe.anvilcraft.command.TickSprintVoteCommand;
import dev.dubhe.anvilcraft.init.ModInspections;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class ModCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(AnvilCraft.MOD_ID);
        ModInspections.INSTANCE.registerCommand(root);
        BlueprintCommand.registerCommand(root);
        PowerGridCommand.registerCommand(root);
        MultiphaseCommand.registerCommand(root);
        MultiBlockCommand.registerCommand(root);
        OverseerCommand.registerCommand(root);
        TickSprintVoteCommand.registerCommand(root);
        StorageCommand.registerCommand(root);
        NoPowerChallengeCommand.registerCommand(root);
        dispatcher.register(root);
    }
}
