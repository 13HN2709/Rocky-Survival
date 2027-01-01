package de.firetvstick2k2.rockysurvival;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Local index only. Categories never participate in a filesystem path. */
final class VideoCatalog {
    static final String ROOT="";
    static final int MAX_ENTRIES=1000,MAX_CATEGORIES=128;
    record Entry(String id,String name,long bytes,String categoryId) {}
    record Category(String id,String name) {}
    private final List<Entry> entries=new ArrayList<>();
    private final List<Category> categories=new ArrayList<>();

    static String validName(String name){
        String s=name==null?"":name.trim();
        if(s.isEmpty()||s.length()>120)throw new IllegalArgumentException("Invalid name");
        return s;
    }
    static String categoryName(String name){
        String s=name==null?"":name.trim();
        if(s.isEmpty()||s.length()>64||s.equals(".")||s.equals("..")||s.contains("/")||s.contains("\\")
            ||s.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT)
            ||s.equalsIgnoreCase("Ohne Kategorie"))throw new IllegalArgumentException("Invalid category");
        return s;
    }
    static String validId(String id){
        if(id==null||!UUID.fromString(id).toString().equals(id))throw new IllegalArgumentException("Invalid id");
        return id;
    }
    static VideoCatalog read(String indexJson,String categoriesJson) throws Exception{
        VideoCatalog result=new VideoCatalog();
        JSONArray folders=new JSONArray(categoriesJson),index=new JSONArray(indexJson);
        if(folders.length()>MAX_CATEGORIES||index.length()>MAX_ENTRIES)throw new IOException("Catalog too large");
        for(int i=0;i<folders.length();i++){
            JSONObject row=folders.getJSONObject(i);
            result.createCategory(row.getString("id"),row.getString("name"));
        }
        Set<String> seen=new HashSet<>();
        for(int i=0;i<index.length();i++){
            JSONObject row=index.getJSONObject(i);
            String id=validId(row.getString("id"));
            long bytes=row.getLong("bytes");
            if(bytes<1||!seen.add(id))throw new IOException("Invalid video index");
            // Legacy rows lack category; any orphan remains visible at root.
            String category=result.existingOrRoot(row.optString("category",ROOT));
            result.entries.add(new Entry(id,validName(row.getString("name")),bytes,category));
        }
        return result;
    }
    JSONArray indexJson() throws Exception{
        JSONArray array=new JSONArray();
        for(Entry item:entries){
            JSONObject row=new JSONObject();
            row.put("id",item.id()).put("name",item.name()).put("bytes",item.bytes()).put("category",item.categoryId());
            array.put(row);
        }
        return array;
    }
    JSONArray categoriesJson() throws Exception{
        JSONArray array=new JSONArray();
        for(Category category:categories)array.put(new JSONObject().put("id",category.id()).put("name",category.name()));
        return array;
    }
    Category category(String id){
        for(Category c:categories)if(c.id().equals(id))return c;
        return null;
    }
    Entry entry(String id){
        for(Entry e:entries)if(e.id().equals(id))return e;
        return null;
    }
    String existingOrRoot(String id){return category(id)==null?ROOT:id;}
    private String requireCategory(String id) throws IOException{
        if(ROOT.equals(id)||category(id)!=null)return id;
        throw new IOException("Category no longer exists");
    }
    private void uniqueName(String name,String except){
        for(Category c:categories)if(!c.id().equals(except)&&c.name().equalsIgnoreCase(name))
            throw new IllegalArgumentException("Duplicate category");
    }
    Category createCategory(String id,String name) throws IOException{
        validId(id);name=categoryName(name);uniqueName(name,id);
        if(categories.size()>=MAX_CATEGORIES||category(id)!=null)throw new IOException("Category limit or duplicate ID");
        Category created=new Category(id,name);categories.add(created);return created;
    }
    void renameCategory(String id,String name) throws IOException{
        name=categoryName(name);uniqueName(name,id);
        for(int i=0;i<categories.size();i++)if(categories.get(i).id().equals(id)){
            categories.set(i,new Category(id,name));return;
        }
        throw new IOException("Category no longer exists");
    }
    void removeCategory(String id) throws IOException{
        Category old=category(id);if(old==null)throw new IOException("Category no longer exists");
        // Remove the folder, not its contents. All videos return to the root.
        for(int i=0;i<entries.size();i++){
            Entry e=entries.get(i);if(e.categoryId().equals(id))
                entries.set(i,new Entry(e.id(),e.name(),e.bytes(),ROOT));
        }
        categories.remove(old);
    }
    Entry add(String id,String name,long bytes,String categoryId) throws IOException{
        validId(id);name=validName(name);
        if(entries.size()>=MAX_ENTRIES||bytes<1||entry(id)!=null)throw new IOException("Invalid new video");
        Entry added=new Entry(id,name,bytes,existingOrRoot(categoryId));entries.add(added);return added;
    }
    private int indexOf(String id) throws IOException{
        for(int i=0;i<entries.size();i++)if(entries.get(i).id().equals(id))return i;
        throw new IOException("Video no longer exists");
    }
    void move(String id,String categoryId) throws IOException{
        String to=requireCategory(categoryId);
        int i=indexOf(id);Entry e=entries.get(i);entries.set(i,new Entry(e.id(),e.name(),e.bytes(),to));
    }
    void rename(String id,String name) throws IOException{
        name=validName(name);int i=indexOf(id);Entry e=entries.get(i);
        entries.set(i,new Entry(e.id(),name,e.bytes(),e.categoryId()));
    }
    void delete(String id) throws IOException{entries.remove(indexOf(id));}
    int size(){return entries.size();}
    List<Category> categories(){
        List<Category> sorted=new ArrayList<>(categories);
        sorted.sort(Comparator.comparing(Category::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Category::id));
        return sorted;
    }
    List<Entry> inCategory(String id){
        List<Entry> sorted=new ArrayList<>();
        for(Entry e:entries)if(e.categoryId().equals(id))sorted.add(e);
        sorted.sort(Comparator.comparing(Entry::name,String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::id));
        return sorted;
    }
    int count(String id){
        int n=0;for(Entry e:entries)if(e.categoryId().equals(id))n++;return n;
    }
}
