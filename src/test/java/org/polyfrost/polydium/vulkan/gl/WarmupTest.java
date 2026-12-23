package org.polyfrost.polydium.vulkan.gl;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import org.polyfrost.polydium.vulkan.test.GlScenes;
import org.polyfrost.polydium.vulkan.test.RedirectedMain;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** Draws the scenes in two processes. The second one may not compile any pipeline at a draw. */
public final class WarmupTest {
    public static void main(String[] args) throws Exception {
        Vk.cacheDirectory = Path.of("warmup");
        if (args.length > 0) {
            GlScenes.main(new String[]{"1"});
            return;
        }
        Path recipes = Vk.cacheDirectory.resolve("vulkan-pipelines.txt");
        Files.deleteIfExists(recipes);
        Files.deleteIfExists(Vk.cacheDirectory.resolve("vulkan-pipelines.bin"));
        List<String> command = new ArrayList<>(List.of(ProcessHandle.current().info().command().orElseThrow()));
        command.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
        command.addAll(List.of("-cp", System.getProperty("java.class.path"), RedirectedMain.class.getName(), WarmupTest.class.getName(), "record"));
        if (new ProcessBuilder(command).inheritIO().start().waitFor() != 0) throw new AssertionError("the first session failed");
        long recorded = Files.readAllLines(recipes).size() - 1;
        Files.write(recipes, List.of("broken 0 1", "0:zz 0 0 0 0 0 0 0", ""), StandardOpenOption.APPEND);

        GlScenes.main(new String[]{"1"});
        if (PipelineWarmup.compiled != 0 || PipelineWarmup.reused < recorded)
            throw new AssertionError("compiled " + PipelineWarmup.compiled + " and reused " + PipelineWarmup.reused + " of " + recorded + " recorded pipelines");
        PipelineWarmup.TASKS.forEach((recipe, task) -> {
            if (task.state() == Future.State.FAILED) throw new AssertionError("could not prepare " + recipe, task.exceptionNow());
        });
        long unused = PipelineWarmup.TASKS.values().stream().filter(task -> task.state() == Future.State.SUCCESS).count();
        System.out.println("warmup ok, reused " + PipelineWarmup.reused + ", prepared " + unused + " more");
    }
}
