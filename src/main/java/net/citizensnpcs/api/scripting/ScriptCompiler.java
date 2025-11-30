package net.citizensnpcs.api.scripting;

import com.google.common.base.Function;
import com.google.common.base.Throwables;
import com.google.common.collect.Lists;
import com.google.common.collect.MapMaker;
import com.google.common.collect.Maps;
import com.google.common.io.Closeables;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.Invocable;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import javax.script.SimpleBindings;
import javax.script.SimpleScriptContext;
import net.citizensnpcs.api.util.Messaging;

public class ScriptCompiler {
   private final WeakReference<ClassLoader> classLoader;
   private final ScriptEngineManager engineManager;
   private final Map<String, ScriptEngine> engines = Maps.newHashMap();
   private final ExecutorService executor = Executors.newCachedThreadPool(new ThreadFactory() {
      int n = 1;

      @Override
      public Thread newThread(Runnable r) {
         return new Thread(r, "Citizens Script Compiler #" + this.n++);
      }
   });
   private final Function<File, ScriptCompiler.ScriptSource> fileEngineConverter = new Function<File, ScriptCompiler.ScriptSource>() {
      public ScriptCompiler.ScriptSource apply(File file) {
         if (!file.isFile()) {
            return null;
         } else {
            String fileName = file.getName();
            String extension = fileName.substring(fileName.lastIndexOf(46) + 1);
            ScriptEngine engine = ScriptCompiler.this.loadEngine(extension);
            return engine == null ? null : new ScriptCompiler.ScriptSource(file, engine);
         }
      }
   };
   private final List<ContextProvider> globalContextProviders = Lists.newArrayList();
   private static final Map<String, ScriptFactory> CACHE = new MapMaker().weakValues().makeMap();
   private static boolean CLASSLOADER_OVERRIDE_ENABLED;
   private static Method GET_APPLICATION_CLASS_LOADER;
   private static Method GET_GLOBAL;
   private static Method INIT_APPLICATION_CLASS_LOADER;

   public ScriptCompiler(ClassLoader overrideClassLoader) {
      this.engineManager = new ScriptEngineManager(overrideClassLoader);
      this.classLoader = new WeakReference<>(overrideClassLoader);
   }

   public boolean canCompile(File file) {
      return this.fileEngineConverter.apply(file) != null;
   }

   public ScriptCompiler.CompileTaskBuilder compile(File file) {
      if (file == null) {
         throw new IllegalArgumentException("file should not be null");
      } else {
         ScriptCompiler.ScriptSource source = (ScriptCompiler.ScriptSource)this.fileEngineConverter.apply(file);
         if (source == null) {
            throw new IllegalArgumentException("could not recognise file");
         } else {
            return new ScriptCompiler.CompileTaskBuilder(source);
         }
      }
   }

   public ScriptCompiler.CompileTaskBuilder compile(String src, String identifier, String extension) {
      if (src == null) {
         throw new IllegalArgumentException("source must not be null");
      } else {
         return new ScriptCompiler.CompileTaskBuilder(new ScriptCompiler.ScriptSource(src, identifier, this.loadEngine(extension)));
      }
   }

   public void interrupt() {
      this.executor.shutdownNow();
   }

   private ScriptEngine loadEngine(String extension) {
      ScriptEngine engine = this.engines.get(extension);
      if (engine != null) {
         return engine;
      } else {
         ScriptEngine search = null;
         if (extension.equals("js") || extension.equals("javascript")) {
            search = this.engineManager.getEngineByName("graal.js");
            if (search == null) {
               search = this.engineManager.getEngineByName("nashorn");
            }
         }

         if (search == null) {
            search = this.engineManager.getEngineByExtension(extension);
         }

         if (search == null || search instanceof Compilable && search instanceof Invocable) {
            if (search != null) {
               search = this.tryUpdateClassLoader(search);
            }
         } else {
            search = null;
         }

         this.engines.put(extension, search);
         ClassLoader cl = this.classLoader.get();
         if (cl != null) {
            this.updateSunClassLoader(cl);
         }

         return search;
      }
   }

   public void registerGlobalContextProvider(ContextProvider provider) {
      if (!this.globalContextProviders.contains(provider)) {
         this.globalContextProviders.add(provider);
      }
   }

   public void run(String code, String extension) throws ScriptException {
      this.run(code, extension, null);
   }

   public void run(String code, String extension, Map<String, Object> vars) throws ScriptException {
      ScriptEngine engine = this.loadEngine(extension);
      if (engine == null) {
         throw new ScriptException("Couldn't load engine with extension " + extension);
      } else {
         ScriptContext context = new SimpleScriptContext();
         if (vars != null) {
            context.setBindings(new SimpleBindings(vars), 100);
         }

         engine.eval(extension, context);
      }
   }

   private ScriptEngine tryUpdateClassLoader(ScriptEngine search) {
      ScriptEngineFactory factory = search.getFactory();

      try {
         Method method = factory.getClass().getMethod("getScriptEngine", ClassLoader.class);
         ClassLoader loader = this.classLoader.get();
         return loader == null ? search : (ScriptEngine)method.invoke(factory, this.classLoader.get());
      } catch (Exception var5) {
         return search;
      }
   }

   private void updateSunClassLoader(ClassLoader cl) {
      if (CLASSLOADER_OVERRIDE_ENABLED) {
         try {
            Object global = GET_GLOBAL.invoke(null);
            if (GET_APPLICATION_CLASS_LOADER.invoke(global) == null) {
               INIT_APPLICATION_CLASS_LOADER.invoke(global, cl);
            }
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }
   }

   static {
      try {
         Class<?> CONTEXT_FACTORY = Class.forName("sun.org.mozilla.javascript.internal.ContextFactory");
         GET_APPLICATION_CLASS_LOADER = CONTEXT_FACTORY.getDeclaredMethod("getApplicationClassLoader");
         GET_APPLICATION_CLASS_LOADER.setAccessible(true);
         GET_GLOBAL = CONTEXT_FACTORY.getDeclaredMethod("getGlobal");
         GET_GLOBAL.setAccessible(true);
         INIT_APPLICATION_CLASS_LOADER = CONTEXT_FACTORY.getDeclaredMethod("initApplicationClassLoader", ClassLoader.class);
         INIT_APPLICATION_CLASS_LOADER.setAccessible(true);
         CLASSLOADER_OVERRIDE_ENABLED = true;
      } catch (Exception var1) {
         Messaging.debug("Unable to find Rhino classes - javascript scripts won't see non-CraftBukkit classes");
      }
   }

   private class CompileTask implements Callable<ScriptFactory> {
      private final boolean cache;
      private final CompileCallback[] callbacks;
      private final ContextProvider[] contextProviders;
      private final ScriptCompiler.ScriptSource engine;

      public CompileTask(ScriptCompiler.CompileTaskBuilder builder) {
         List<ContextProvider> copy = Lists.newArrayList(builder.contextProviders);
         copy.addAll(ScriptCompiler.this.globalContextProviders);
         this.contextProviders = copy.toArray(new ContextProvider[copy.size()]);
         this.callbacks = builder.callbacks.toArray(new CompileCallback[builder.callbacks.size()]);
         this.engine = builder.engine;
         this.cache = builder.cache;
      }

      public ScriptFactory call() {
         if (this.cache && ScriptCompiler.CACHE.containsKey(this.engine.getIdentifier())) {
            return ScriptCompiler.CACHE.get(this.engine.getIdentifier());
         } else {
            Compilable compiler = (Compilable)this.engine.engine;
            Reader reader = null;

            try {
               CompiledScript src = compiler.compile(reader = this.engine.getReader());
               ScriptFactory compiled = new SimpleScriptFactory(src, this.contextProviders);
               if (this.cache) {
                  ScriptCompiler.CACHE.put(this.engine.getIdentifier(), compiled);
               }

               for (CompileCallback callback : this.callbacks) {
                  callback.onScriptCompiled(this.engine.getIdentifier(), compiled);
               }

               return compiled;
            } catch (IOException var14) {
               Messaging.severe("IO error while reading a file for scripting.");
               var14.printStackTrace();
            } catch (ScriptException var15) {
               Messaging.severe("Compile error while parsing script.");
               Throwables.getRootCause(var15).printStackTrace();
            } catch (Throwable var16) {
               Messaging.severe("Unexpected error while parsing script.");
               var16.printStackTrace();
            } finally {
               Closeables.closeQuietly(reader);
            }

            return null;
         }
      }
   }

   public class CompileTaskBuilder {
      private boolean cache;
      private final List<CompileCallback> callbacks = Lists.newArrayList();
      private final List<ContextProvider> contextProviders = Lists.newArrayList();
      private final ScriptCompiler.ScriptSource engine;

      private CompileTaskBuilder(ScriptCompiler.ScriptSource engine) {
         this.engine = engine;
      }

      public Future<ScriptFactory> beginWithFuture() {
         ScriptCompiler.CompileTask task = ScriptCompiler.this.new CompileTask(this);
         return ScriptCompiler.this.executor.submit(task);
      }

      public ScriptCompiler.CompileTaskBuilder cache(boolean cache) {
         this.cache = cache;
         return this;
      }

      public ScriptCompiler.CompileTaskBuilder withCallback(CompileCallback callback) {
         this.callbacks.add(callback);
         return this;
      }

      public ScriptCompiler.CompileTaskBuilder withContextProvider(ContextProvider provider) {
         this.contextProviders.add(provider);
         return this;
      }
   }

   private static class ScriptSource {
      private final ScriptEngine engine;
      private final File file;
      private final String identifier;
      private final String src;

      private ScriptSource(File file, ScriptEngine engine) {
         this.file = file;
         this.identifier = file.getAbsolutePath();
         this.engine = engine;
         this.src = null;
      }

      private ScriptSource(String src, String identifier, ScriptEngine engine) {
         this.src = src;
         this.identifier = identifier;
         this.engine = engine;
         this.file = null;
      }

      public String getIdentifier() {
         return this.identifier;
      }

      public Reader getReader() throws FileNotFoundException {
         return (Reader)(this.file == null ? new StringReader(this.src) : new FileReader(this.file));
      }
   }
}
