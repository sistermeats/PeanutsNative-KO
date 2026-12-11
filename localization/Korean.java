package dev.nxnative.android;

import android.app.Activity;
import android.app.Application;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.EditText;
import org.json.JSONObject;
import java.util.*;

/** Korean display adapter. Never changes stored settings, paths, input fields or native data. */
public final class Korean {
    private static Map<String,String> words = Collections.emptyMap();
    private static Map<String,String> folded = Collections.emptyMap();
    private static final Map<String,String> cache = new LinkedHashMap<String,String>(256, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String,String> e) { return size() > 2048; }
    };
    private static final Set<View> watched = Collections.newSetFromMap(new WeakHashMap<>());
    private static List<String> prefixes = Collections.emptyList();
    private static final java.util.regex.Pattern FORMAT = java.util.regex.Pattern.compile("%(?:(\\d+)\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]");
    private static List<Template> templates = Collections.emptyList();
    private Korean() {}

    public static void install(Application app) {
        try (java.io.InputStream in = app.getAssets().open("korean-ui.json")) {
            JSONObject json = new JSONObject(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            Map<String,String> map = new HashMap<>();
            for (Iterator<String> it=json.keys();it.hasNext();) { String k=it.next();map.put(k,json.getString(k)); }
            words=map;
            Map<String,String> lower=new HashMap<>();for(String k:map.keySet())lower.put(k.toLowerCase(Locale.ROOT),map.get(k));folded=lower;
            List<String> p=new ArrayList<>();
            for(String k:map.keySet()) if(k.length()>=12 && (k.endsWith(" ") || k.endsWith(": ")) && !k.contains("\n")) p.add(k);
            p.sort((a,b)->Integer.compare(b.length(),a.length())); prefixes=p;
            List<Template> ts=new ArrayList<>();
            for(String k:map.keySet()) if(FORMAT.matcher(k).find() && k.length()>8) {
                try { ts.add(new Template(k,map.get(k))); } catch(Exception ignored) {}
            }
            templates=ts;
        } catch(Exception e) { android.util.Log.e("KoreanUI", "Could not load Korean display text", e); }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            public void onActivityCreated(Activity a, Bundle b) { watch(a.getWindow().getDecorView()); }
            public void onActivityResumed(Activity a) { watch(a.getWindow().getDecorView()); a.setTitle(t(a.getTitle())); }
            public void onActivityStarted(Activity a) {}
            public void onActivityPaused(Activity a) {}
            public void onActivityStopped(Activity a) {}
            public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            public void onActivityDestroyed(Activity a) {}
        });
    }

    public static CharSequence t(CharSequence input) {
        if(input==null || input.length()==0) return input;
        if(!original(input).equals(input.toString())) return input;
        // Preserve the upstream offsets and behavior of clickable license/help links.
        if(input instanceof android.text.Spanned && ((android.text.Spanned)input).getSpans(0,input.length(),android.text.style.ClickableSpan.class).length>0) return input;
        String raw=input.toString();
        String direct=words.get(raw); if(direct!=null) return marked(raw,direct);
        if(raw.equals(raw.toUpperCase(Locale.ROOT))) {direct=folded.get(raw.toLowerCase(Locale.ROOT));if(direct!=null)return marked(raw,direct);}
        synchronized(cache) { String v=cache.get(raw);if(v!=null)return marked(raw,v); }
        String result=translate(raw);
        synchronized(cache) { cache.put(raw,result); }
        return result.equals(raw)?input:marked(raw,result);
    }
    /** Metadata survives TextView's SpannedString copy and keeps UI routing in English. */
    private static CharSequence marked(String english,String korean) {
        if(english.equals(korean))return english;
        android.text.SpannableString text=new android.text.SpannableString(korean);
        text.setSpan(new android.text.Annotation("peanuts-ko-original",english),0,text.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }
    public static String original(CharSequence value) {
        if(value==null)return "";
        if(value instanceof android.text.Spanned) {
            android.text.Annotation[] markers=((android.text.Spanned)value).getSpans(0,value.length(),android.text.Annotation.class);
            for(android.text.Annotation a:markers)if(a.getKey().equals("peanuts-ko-original"))return a.getValue();
        }
        return value.toString();
    }
    public static String s(CharSequence input) { CharSequence value=t(input); return value==null?null:value.toString(); }
    public static int t(int resourceId) { return resourceId; }
    private static String translate(String s) {
        String v=words.get(s);if(v!=null)return v;
        for(Template template:templates) {v=template.apply(s);if(v!=null)return v;}
        String trim=s.trim();v=words.get(trim);
        if(v!=null) { int at=s.indexOf(trim);return s.substring(0,at)+v+s.substring(at+trim.length()); }
        if(s.contains("\n")) {
            String[] lines=s.split("\n",-1);
            for(int i=0;i<lines.length;i++) lines[i]=translateLine(lines[i]);
            return String.join("\n",lines);
        }
        return translateLine(s);
    }
    private static String translateLine(String s) {
        String v=words.get(s);if(v!=null)return v;
        java.util.regex.Matcher numbered=java.util.regex.Pattern.compile("^(\\d+\\s+)([A-Za-z].*)$").matcher(s);
        if(numbered.matches()) {v=words.get(numbered.group(2));if(v!=null)return numbered.group(1)+v;}
        for(String sep:new String[]{" · ", " • ", " — ", ": "}) {
            int at=s.indexOf(sep);
            if(at>0) {
                String head=s.substring(0,at),tail=s.substring(at+sep.length());
                String a=words.get(head),b=words.get(tail);
                if(a!=null || b!=null)return (a==null?head:a)+sep+(b==null?tail:b);
            }
        }
        for(String k:prefixes) if(s.startsWith(k))return words.get(k)+" "+s.substring(k.length());
        return s;
    }
    private static final class Template {
        final java.util.regex.Pattern pattern; final String target; final String prefix;
        final List<Integer> positions=new ArrayList<>();
        Template(String source,String target) {
            this.target=target;
            java.util.regex.Matcher m=FORMAT.matcher(source);StringBuilder regex=new StringBuilder("^");int at=0,index=0;
            String first="";
            while(m.find()) {
                if(index==0)first=source.substring(0,m.start());
                regex.append(java.util.regex.Pattern.quote(source.substring(at,m.start())));
                if(m.group().equals("%%"))regex.append("%");
                else {regex.append("(.+?)");positions.add(m.group(1)==null?index:Integer.parseInt(m.group(1))-1);index++;}
                at=m.end();
            }
            regex.append(java.util.regex.Pattern.quote(source.substring(at))).append("$");
            if(first.trim().length()<4) throw new IllegalArgumentException("Unqualified template");
            prefix=first;pattern=java.util.regex.Pattern.compile(regex.toString(),java.util.regex.Pattern.DOTALL);
        }
        String apply(String source) {
            if(!source.startsWith(prefix))return null;
            java.util.regex.Matcher match=pattern.matcher(source);if(!match.matches())return null;
            Map<Integer,String> values=new HashMap<>();for(int i=0;i<positions.size();i++)values.put(positions.get(i),match.group(i+1));
            java.util.regex.Matcher m=FORMAT.matcher(target);StringBuffer out=new StringBuffer();int index=0;
            while(m.find()) {
                String replacement;
                if(m.group().equals("%%"))replacement="%";
                else {replacement=values.get(m.group(1)==null?index:Integer.parseInt(m.group(1))-1);index++;if(replacement==null)return null;}
                m.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(replacement));
            }
            m.appendTail(out);return out.toString();
        }
    }
    public static void watch(View root) {
        if(root==null || !watched.add(root))return;
        java.lang.ref.WeakReference<View> ref=new java.lang.ref.WeakReference<>(root);
        root.getViewTreeObserver().addOnGlobalLayoutListener(()->{View v=ref.get();if(v!=null)walk(v);});
        root.post(()->walk(root));
    }
    private static void walk(View v) {
        if(v instanceof TextView) {
            TextView text=(TextView)v;
            if(!(v instanceof EditText) && !text.isTextSelectable()) {
                CharSequence old=text.getText(), next=t(old);
                if(!android.text.TextUtils.equals(old,next))text.setText(next);
            }
            CharSequence hint=text.getHint(),next=t(hint);
            if(!android.text.TextUtils.equals(hint,next))text.setHint(next);
        }
        if(v instanceof ViewGroup) {ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)walk(g.getChildAt(i));}
    }
    /** Hooks separate dialog windows without replacing the app's show listeners. */
    public static class Builder extends AlertDialog.Builder {
        public Builder(Context c){super(c);}
        public Builder(Context c,int theme){super(c,theme);}
        @Override public AlertDialog create(){AlertDialog d=super.create();watch(d.getWindow().getDecorView());return d;}
    }
}
