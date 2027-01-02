package de.firetvstick2k2.rockysurvival;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Immutable local cookbook index. Built-in guide entries keep their stable IDs and sources. */
public final class RecipeBook {
    public static final String ALL="all", OWN="own", UNCATEGORIZED="";
    public static final int MAX_RECIPES=200, MAX_CATEGORIES=64, MAX_TITLE=120, MAX_CATEGORY=64, MAX_TEXT=6000;
    public record Category(String id,String name) {
        public Category {
            if(id==null||!id.matches("category-[a-z0-9-]{1,48}"))throw new IllegalArgumentException("Kategorie-ID ungültig");
            name=required(name,MAX_CATEGORY,"Kategorie");
            if(name.equalsIgnoreCase("Alle Rezepte")||name.equalsIgnoreCase("Eigene Rezepte")||name.equalsIgnoreCase("Ohne Kategorie"))throw new IllegalArgumentException("Dieser Name ist bereits reserviert");
        }
    }
    public record Recipe(String id,String title,String ingredients,String preparation) {
        public Recipe {
            if(id==null||!id.matches("own-[a-z0-9-]{1,48}"))throw new IllegalArgumentException("Rezept-ID ungültig");
            title=required(title,MAX_TITLE,"Titel");ingredients=required(ingredients,MAX_TEXT,"Zutaten");
            preparation=required(preparation,MAX_TEXT,"Zubereitung");
        }
    }
    private final Map<String,Category> categories;
    private final Map<String,Recipe> own;
    private final Map<String,String> placement;

    public RecipeBook(List<Category> categories,List<Recipe> recipes,Map<String,String> placement){
        if(categories.size()>MAX_CATEGORIES||recipes.size()>MAX_RECIPES)throw new IllegalArgumentException("Kochbuch zu groß");
        Map<String,Category> c=new LinkedHashMap<>();
        java.util.Set<String> names=new java.util.HashSet<>();
        for(Category category:categories){
            if(!names.add(category.name().toLowerCase(java.util.Locale.ROOT))||c.put(category.id(),category)!=null)throw new IllegalArgumentException("Doppelte Kategorie");
        }
        Map<String,Recipe> r=new LinkedHashMap<>();
        for(Recipe recipe:recipes)if(r.put(recipe.id(),recipe)!=null)throw new IllegalArgumentException("Doppeltes Rezept");
        Map<String,String> p=new LinkedHashMap<>();
        for(Map.Entry<String,String> entry:placement.entrySet()){
            // Retain assignments for a temporarily missing built-in recipe across app updates.
            if(entry.getKey()==null||!entry.getKey().matches("[a-z0-9-]{1,80}")||
                (entry.getKey().startsWith("own-")&&!r.containsKey(entry.getKey()))||!c.containsKey(entry.getValue()))
                throw new IllegalArgumentException("Ungültige Zuordnung");
            p.put(entry.getKey(),entry.getValue());
        }
        if(p.size()>MAX_RECIPES+512)throw new IllegalArgumentException("Zu viele Zuordnungen");
        this.categories=Collections.unmodifiableMap(c);own=Collections.unmodifiableMap(r);this.placement=Collections.unmodifiableMap(p);
    }
    public static RecipeBook initial(){
        List<Category> c=new ArrayList<>();
        c.add(new Category("category-cold","Ohne Kocher"));c.add(new Category("category-pot","Ein Topf"));c.add(new Category("category-pan","Pfanne & Brot"));
        Map<String,String> p=new LinkedHashMap<>();
        for(String id:new String[]{"cold-beans","crispbread-peanut","muesli-milk","chickpea-corn","tuna-crispbread","fruit-muesli"})p.put(id,"category-cold");
        for(String id:new String[]{"oatmeal","lentil-soup","couscous","tomato-pasta","rice-peas","potato-mash","chickpea-tomato","red-lentil-tomato","instant-semolina","pasta-tuna"})p.put(id,"category-pot");
        for(String id:new String[]{"flatbread","pan-oat-flatbread","pan-potato-beans","pan-fruit-toast"})p.put(id,"category-pan");
        return new RecipeBook(c,Collections.emptyList(),p);
    }
    static String required(String value,int max,String label){
        String cleaned=value==null?"":value.trim();
        if(cleaned.isEmpty()||cleaned.length()>max)throw new IllegalArgumentException(label+" eingeben (max. "+max+" Zeichen)");
        return cleaned;
    }
    public List<Category> categories(){return new ArrayList<>(categories.values());}
    public List<Recipe> own(){return new ArrayList<>(own.values());}
    public Map<String,String> placements(){return placement;}
    public Category category(String id){return categories.get(id);}
    public Recipe recipe(String id){return own.get(id);}
    public String categoryOf(String id){return placement.getOrDefault(id,UNCATEGORIZED);}
    public boolean hasFilter(String id){return ALL.equals(id)||OWN.equals(id)||UNCATEGORIZED.equals(id)||categories.containsKey(id);}
    public String categoryName(String id){
        if(ALL.equals(id))return "Alle Rezepte";
        if(OWN.equals(id))return "Eigene Rezepte";
        Category c=category(id);return c==null?"Ohne Kategorie":c.name();
    }
    public static boolean builtIn(String id){OutdoorGuide.Entry e=OutdoorGuide.find(id);return e!=null&&e.category()==OutdoorGuide.Category.COOK;}
    public List<String> ids(String filter){
        List<String> result=new ArrayList<>();
        for(OutdoorGuide.Entry e:OutdoorGuide.all())if(e.category()==OutdoorGuide.Category.COOK&&(ALL.equals(filter)||categoryOf(e.id()).equals(filter)))result.add(e.id());
        for(Recipe r:own.values())if(ALL.equals(filter)||OWN.equals(filter)||categoryOf(r.id()).equals(filter))result.add(r.id());
        return result;
    }
    public RecipeBook addCategory(String name){
        List<Category> c=categories();c.add(new Category("category-"+UUID.randomUUID(),name));return new RecipeBook(c,own(),placement);
    }
    public RecipeBook renameCategory(String id,String name){
        if(!categories.containsKey(id))throw new IllegalArgumentException("Kategorie fehlt");
        List<Category> c=new ArrayList<>();
        for(Category old:categories.values())c.add(old.id().equals(id)?new Category(id,name):old);
        return new RecipeBook(c,own(),placement);
    }
    public RecipeBook removeCategory(String id){
        if(!categories.containsKey(id))throw new IllegalArgumentException("Kategorie fehlt");
        List<Category> c=categories();c.remove(categories.get(id));
        Map<String,String> p=new LinkedHashMap<>(placement);p.values().removeAll(Collections.singleton(id));
        return new RecipeBook(c,own(),p);
    }
    public RecipeBook saveRecipe(String id,String title,String ingredients,String preparation,String target){
        if(id!=null&&!own.containsKey(id))throw new IllegalArgumentException("Rezept fehlt");
        if(!UNCATEGORIZED.equals(target)&&!categories.containsKey(target))throw new IllegalArgumentException("Kategorie fehlt");
        String actual=id==null?"own-"+UUID.randomUUID():id;
        Map<String,Recipe> r=new LinkedHashMap<>(own);
        r.put(actual,new Recipe(actual,title,ingredients,preparation));
        Map<String,String> p=new LinkedHashMap<>(placement);
        if(UNCATEGORIZED.equals(target))p.remove(actual);else p.put(actual,target);
        return new RecipeBook(categories(),new ArrayList<>(r.values()),p);
    }
    public RecipeBook move(String id,String target){
        if(!builtIn(id)&&!own.containsKey(id))throw new IllegalArgumentException("Rezept fehlt");
        if(!UNCATEGORIZED.equals(target)&&!categories.containsKey(target))throw new IllegalArgumentException("Kategorie fehlt");
        Map<String,String> p=new LinkedHashMap<>(placement);
        if(UNCATEGORIZED.equals(target))p.remove(id);else p.put(id,target);
        return new RecipeBook(categories(),own(),p);
    }
    public RecipeBook deleteOwn(String id){
        if(!own.containsKey(id))throw new IllegalArgumentException("Nur eigene Rezepte können gelöscht werden");
        List<Recipe> r=own();r.remove(own.get(id));Map<String,String> p=new LinkedHashMap<>(placement);p.remove(id);
        return new RecipeBook(categories(),r,p);
    }
}
