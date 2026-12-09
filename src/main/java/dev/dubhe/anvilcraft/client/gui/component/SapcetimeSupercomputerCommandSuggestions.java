package dev.dubhe.anvilcraft.client.gui.component;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.util.FormattedCharSequence;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Consumer;

public class SapcetimeSupercomputerCommandSuggestions extends CommandSuggestions {
    private final Consumer<CommandDispatcher<SuggestionContext>> commandFactory;

    public SapcetimeSupercomputerCommandSuggestions(
        Minecraft minecraft,
        Screen screen,
        EditBox input,
        Font font,
        boolean commandsOnly,
        boolean onlyShowIfCursorPastError,
        int lineStartOffset,
        int suggestionLineLimit,
        boolean anchorToBottom,
        int fillColor,
        Consumer<CommandDispatcher<SuggestionContext>> commandFactory
    ) {
        super(
            minecraft,
            screen,
            input,
            font,
            commandsOnly,
            onlyShowIfCursorPastError,
            lineStartOffset,
            suggestionLineLimit,
            anchorToBottom,
            fillColor
        );
        this.commandFactory = commandFactory;
    }

    private static SuggestionBox buildCommands(Consumer<CommandDispatcher<SuggestionContext>> consumer) {
        CommandDispatcher<SuggestionContext> dispatcher = new CommandDispatcher<>();
        if (Minecraft.getInstance().level != null) {
            consumer.accept(dispatcher);
        }
        return new SuggestionBox(dispatcher);
    }

    @Override
    public void updateCommandInfo() {
        String command = this.input.getValue();
        if (this.currentParse != null && !this.currentParse.parseResults().getReader().getString().equals(command)) {
            this.currentParse = null;
            this.currentParseIsCommand = false;
            this.currentParseIsMessage = false;
        }

        if (!this.keepSuggestions) {
            this.input.setSuggestion(null);
            this.suggestions = null;
        }

        this.commandUsage.clear();
        LocalPlayer player = this.minecraft.player;
        if (player == null) {
            this.pendingSuggestions = null;
            return;
        }
        SuggestionContext suggestionProvider = player.connection.getSuggestionsProvider();
        StringReader reader = new StringReader(command);
        boolean startsWithSlash = reader.canRead() && reader.peek() == '/';
        if (startsWithSlash) {
            reader.skip();
        }

        boolean isCommand = this.commandsOnly || startsWithSlash;
        int cursorPosition = this.input.getCursorPosition();
        if (isCommand) {
            SuggestionBox commands = SapcetimeSupercomputerCommandSuggestions.buildCommands(this.commandFactory);
            if (this.currentParse == null) {
                this.currentParse = commands.parse(reader, suggestionProvider);
                this.currentParseIsCommand = true;
                this.currentParseIsMessage = this.currentParse.hasMessageArguments();
            }
            var currentParse = Objects.requireNonNull(this.currentParse);

            int parseStart = this.onlyShowIfCursorPastError ? reader.getCursor() : 1;
            if (cursorPosition >= parseStart && (this.suggestions == null || !this.keepSuggestions)) {
                var pendingSuggestions = currentParse.computeSuggestions(cursorPosition);
                this.pendingSuggestions = pendingSuggestions;
                pendingSuggestions.thenAccept(suggestionResult -> {
                    if (pendingSuggestions.isDone()) {
                        this.updateUsageInfo(currentParse.parseResults(), suggestionResult);
                    }
                });
            }
        } else if (!command.isBlank()) {
            this.currentParseIsMessage = true;
            String partialCommand = command.substring(0, cursorPosition);
            int lastWord = CommandSuggestions.getLastWordIndex(partialCommand);
            Collection<String> nonCommandSuggestions = suggestionProvider.customTabSuggestions();
            this.pendingSuggestions = SuggestionContext.suggest(
                nonCommandSuggestions, new SuggestionsBuilder(partialCommand, lastWord)
            );
            if (this.currentParseIsMessage && !this.messagesAllowed) {
                this.commandUsage.add(CommandSuggestions.MESSAGES_NOT_ALLOWED_TEXT.getVisualOrderText());
            }

            this.recomputeUsageBoxWidth();
            this.commandUsagePosition = 0;
        } else {
            this.pendingSuggestions = null;
        }
    }

    @Override
    public void extractUsage(GuiGraphicsExtractor graphics) {
        int i = 0;

        for (FormattedCharSequence formattedcharsequence : this.commandUsage) {
            int j = this.anchorToBottom ? this.screen.height - 14 - 13 * i : 72 + 12 * i;
            graphics.fill(
                    this.commandUsagePosition - 1, j, this.commandUsagePosition + this.commandUsageWidth + 1,
                    j + 12, this.fillColor
            );
            graphics.text(this.font, formattedcharsequence, this.commandUsagePosition, j + 2, -1);
            i++;
        }
    }
}
