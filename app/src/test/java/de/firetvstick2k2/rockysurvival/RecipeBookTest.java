package de.firetvstick2k2.rockysurvival;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import static org.junit.Assert.*;

public class RecipeBookTest {
    @Test public void initialBookContainsTwentyOrganizedBuiltIns(){
        RecipeBook book=RecipeBook.initial();
        assertEquals(20,book.ids(RecipeBook.ALL).size());
        assertEquals(3,book.categories().size());
        assertEquals(6,book.ids("category-cold").size());
        assertEquals(10,book.ids("category-pot").size());
        assertEquals(4,book.ids("category-pan").size());
        assertTrue(book.ids(RecipeBook.UNCATEGORIZED).isEmpty());
        assertTrue(book.ids(RecipeBook.OWN).isEmpty());
    }
    @Test public void ownRecipeCanBeCreatedEditedAndMoved(){
        RecipeBook book=RecipeBook.initial().saveRecipe(null,"  Kartoffelgericht  ","100 g Kartoffeln\nWasser","Kochen","category-pot");
        String id=book.own().get(0).id();
        assertEquals("Kartoffelgericht",book.recipe(id).title());
        assertEquals("100 g Kartoffeln\nWasser",book.recipe(id).ingredients());
        assertEquals(21,book.ids(RecipeBook.ALL).size());
        assertEquals(Collections.singletonList(id),book.ids(RecipeBook.OWN));
        RecipeBook edited=book.saveRecipe(id,"Andere Variante","200 g Kartoffeln","Garen","category-pan");
        assertEquals(id,edited.own().get(0).id());
        assertEquals("category-pan",edited.categoryOf(id));
        assertEquals("category-pot",book.categoryOf(id));
        assertEquals("Garen",edited.recipe(id).preparation());
        assertEquals(21,edited.ids(RecipeBook.ALL).size());
    }
    @Test public void categoryRemovalPreservesRecipesAndBuiltInSource(){
        RecipeBook book=RecipeBook.initial().saveRecipe(null,"Test","Zutaten","Zubereitung","category-cold");
        String id=book.own().get(0).id();
        RecipeBook removed=book.removeCategory("category-cold");
        assertEquals(7,removed.ids(RecipeBook.UNCATEGORIZED).size());
        assertNotNull(removed.recipe(id));
        assertNotNull(OutdoorGuide.find("cold-beans"));
        assertEquals(21,removed.ids(RecipeBook.ALL).size());
        assertNull(removed.category("category-cold"));
    }
    @Test public void renameDoesNotChangePlacementAndMoveIsExclusive(){
        RecipeBook book=RecipeBook.initial().addCategory("Vorrat");
        String id=book.categories().get(3).id();
        book=book.move("flatbread",id).renameCategory(id,"Mehlgerichte");
        assertEquals("Mehlgerichte",book.categoryName(id));
        assertEquals(Collections.singletonList("flatbread"),book.ids(id));
        assertFalse(book.ids("category-pan").contains("flatbread"));
        assertEquals(20,book.ids(RecipeBook.ALL).size());
    }
    @Test public void ownDeletionDoesNotAffectBuiltInAndClearsPlacement(){
        RecipeBook book=RecipeBook.initial().saveRecipe(null,"Test","Zutat","Garen","category-pot");
        String id=book.own().get(0).id();RecipeBook deleted=book.deleteOwn(id);
        assertNull(deleted.recipe(id));assertFalse(deleted.placements().containsKey(id));
        assertEquals(20,deleted.ids(RecipeBook.ALL).size());
        try{deleted.deleteOwn("flatbread");fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void rejectsInvalidInputAndDuplicateCategories(){
        RecipeBook book=RecipeBook.initial();
        try{book.saveRecipe(null," ","Mehl","Garen","");fail();}catch(IllegalArgumentException expected){}
        try{book.saveRecipe(null,"Titel","","Garen","");fail();}catch(IllegalArgumentException expected){}
        try{book.saveRecipe(null,"Titel","Mehl"," ","");fail();}catch(IllegalArgumentException expected){}
        try{book.addCategory("ohne kocher");fail();}catch(IllegalArgumentException expected){}
        try{book.move("flatbread","missing");fail();}catch(IllegalArgumentException expected){}
        try{book.move("notruf","category-pan");fail();}catch(IllegalArgumentException expected){}
    }
    @Test public void reconstructionKeepsIdsCategoriesAndPersonalText(){
        RecipeBook original=RecipeBook.initial().move("flatbread","").saveRecipe(null,"Äpfel","1 Apfel\n1 Brot","Schneiden","category-cold");
        RecipeBook reconstructed=new RecipeBook(original.categories(),original.own(),original.placements());
        assertEquals(original.own(),reconstructed.own());
        assertEquals(original.categories(),reconstructed.categories());
        assertEquals(original.placements(),reconstructed.placements());
        assertEquals(original.ids(""),reconstructed.ids(""));
    }
    @Test public void rejectsDanglingOrDuplicatePersistentData(){
        RecipeBook book=RecipeBook.initial();
        var c=new ArrayList<>(book.categories());c.add(c.get(0));
        try{new RecipeBook(c,book.own(),book.placements());fail();}catch(IllegalArgumentException expected){}
        var p=new LinkedHashMap<>(book.placements());p.put("own-missing","category-pot");
        try{new RecipeBook(book.categories(),book.own(),p);fail();}catch(IllegalArgumentException expected){}
        p.remove("own-missing");p.put("flatbread","category-missing");
        try{new RecipeBook(book.categories(),book.own(),p);fail();}catch(IllegalArgumentException expected){}
    }
}
