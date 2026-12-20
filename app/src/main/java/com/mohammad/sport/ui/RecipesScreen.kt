package com.mohammad.sport.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.repo.RecipeDetailsUi
import com.mohammad.sport.data.repo.LogServingReason
import com.mohammad.sport.data.repo.LogServingResult
import com.mohammad.sport.domain.Recipe
import com.mohammad.sport.domain.RecipeIngredient
import com.mohammad.sport.domain.RecipeNutritionPer100g
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

private val RECIPE_MEALS = listOf(
    "BREAKFAST" to "فطار",
    "LUNCH" to "غدا",
    "DINNER" to "عشا",
    "SNACK" to "سناك"
)

@Composable
fun RecipesScreen(vm: AppViewModel, onBack: () -> Unit) {
    val foods by vm.foods.collectAsStateWithLifecycle()
    var recipes by remember { mutableStateOf<List<RecipeDetailsUi>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var recipeName by rememberSaveable { mutableStateOf("") }
    var servings by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var grams by rememberSaveable { mutableStateOf("") }
    var selectedFood by remember { mutableStateOf<FoodEntity?>(null) }
    var ingredients by remember { mutableStateOf<List<RecipeIngredient>>(emptyList()) }
    var mealType by rememberSaveable { mutableStateOf("") }
    val servingInputs = remember { mutableStateMapOf<Long, String>() }
    val scope = rememberCoroutineScope()

    suspend fun reloadRecipes() {
        loading = true
        try {
            recipes = vm.recipes()
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = "تعذّر تحميل الوصفات المحفوظة."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { reloadRecipes() }

    val candidates = remember(query, foods) {
        if (query.isBlank()) emptyList() else foods.filter { food ->
            food.nameAr.contains(query.trim(), ignoreCase = true) ||
                food.aliasesAr.any { it.contains(query.trim(), ignoreCase = true) }
        }.take(8)
    }

    RecipeManagerContent(
        recipes = recipes,
        loading = loading,
        foods = candidates,
        recipeName = recipeName,
        servings = servings,
        query = query,
        selectedFoodName = selectedFood?.nameAr,
        grams = grams,
        ingredients = ingredients,
        mealType = mealType,
        servingInputs = servingInputs,
        error = error,
        message = message,
        onBack = onBack,
        onNameChange = { recipeName = it },
        onServingsChange = { servings = it },
        onQueryChange = { query = it; selectedFood = null },
        onSelectFood = { selectedFood = it; query = it.nameAr; grams = "" },
        onGramsChange = { grams = it },
        onMealTypeChange = { mealType = it },
        onServingChange = { id, value -> servingInputs[id] = value },
        onAddIngredient = {
            val food = selectedFood
            val amount = parseRecipeDecimal(grams)
            when {
                food == null -> error = "اختار صنفًا من قاعدة الأكل."
                amount == null || !amount.isFinite() || amount <= 0.0 ->
                    error = "اكتب وزن المكوّن بالجرام."
                ingredients.any { it.foodId == food.id } ->
                    error = "المكوّن موجود بالفعل؛ احذف السطر وأضفه بالوزن الجديد."
                else -> {
                    ingredients = ingredients + RecipeIngredient(
                        foodId = food.id,
                        nameSnapshot = food.nameAr,
                        grams = amount,
                        nutritionPer100g = RecipeNutritionPer100g(
                            kcal = food.kcal100,
                            proteinG = food.protein100,
                            carbsG = food.carbs100,
                            fatG = food.fat100
                        )
                    )
                    selectedFood = null
                    query = ""
                    grams = ""
                    error = null
                }
            }
        },
        onRemoveIngredient = { foodId ->
            ingredients = ingredients.filterNot { it.foodId == foodId }
        },
        onSaveRecipe = {
            val servingsValue = parseRecipeDecimal(servings)
            when {
                recipeName.isBlank() -> error = "اكتب اسم الوصفة."
                ingredients.isEmpty() -> error = "أضف مكوّنًا واحدًا على الأقل."
                servingsValue == null || !servingsValue.isFinite() || servingsValue <= 0.0 ->
                    error = "اكتب عدد الحصص بوضوح."
                else -> scope.launch {
                    try {
                        vm.saveRecipe(
                            Recipe(
                                id = UUID.randomUUID().toString(),
                                name = recipeName.trim(),
                                ingredients = ingredients,
                                servings = servingsValue
                            )
                        )
                        recipeName = ""
                        servings = ""
                        ingredients = emptyList()
                        message = "الوصفة اتحفظت بقيم مكوّناتها من قاعدة الأكل."
                        error = null
                        reloadRecipes()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        error = "ما قدرناش نحفظ الوصفة. راجع المكونات وجرب تاني."
                    }
                }
            }
        },
        onLogRecipe = { id, servingsText ->
            val servingsValue = parseRecipeDecimal(servingsText)
            when {
                RECIPE_MEALS.none { it.first == mealType } ->
                    error = "اختار الوجبة الأول."
                servingsValue == null || !servingsValue.isFinite() || servingsValue <= 0.0 ->
                    error = "اكتب عدد الحصص اللي هتسجلها."
                else -> scope.launch {
                    try {
                        when (val result = vm.logRecipeMeal(id, servingsValue, mealType)) {
                            is LogServingResult.Logged -> {
                                message = "الوصفة اتسجلت في يومك من بيانات المكونات المحفوظة."
                                error = null
                            }
                            is LogServingResult.Rejected -> {
                                message = null
                                error = when (result.reason) {
                                    LogServingReason.RECIPE_NOT_FOUND ->
                                        "الوصفة مش موجودة. حدّث القائمة وجرب تاني."
                                    LogServingReason.WEIGHT_UNKNOWN ->
                                        "وزن الوصفة مش معروف، فمش هنقدر نحسب الحصة."
                                    LogServingReason.NUTRITION_UNKNOWN ->
                                        "قيم الوصفة ناقصة، فمش هنقدر نسجلها."
                                    LogServingReason.INVALID_INPUT ->
                                        "اكتب عدد الحصص اللي هتسجلها."
                                }
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        error = "ما قدرناش نسجل الوصفة. حاول تاني."
                    }
                }
            }
        },
        onDeleteRecipe = { id ->
            scope.launch {
                try {
                    vm.deleteRecipe(id)
                    reloadRecipes()
                    error = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    error = "ما قدرناش نحذف الوصفة."
                }
            }
        }
    )
}

@Composable
fun RecipeManagerContent(
    recipes: List<RecipeDetailsUi>,
    loading: Boolean,
    foods: List<FoodEntity>,
    recipeName: String,
    servings: String,
    query: String,
    selectedFoodName: String?,
    grams: String,
    ingredients: List<RecipeIngredient>,
    mealType: String,
    servingInputs: Map<Long, String>,
    error: String?,
    message: String?,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onServingsChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectFood: (FoodEntity) -> Unit,
    onGramsChange: (String) -> Unit,
    onMealTypeChange: (String) -> Unit,
    onServingChange: (Long, String) -> Unit,
    onAddIngredient: () -> Unit,
    onRemoveIngredient: (String) -> Unit,
    onSaveRecipe: () -> Unit,
    onLogRecipe: (Long, String) -> Unit,
    onDeleteRecipe: (Long) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("رجوع لليوم") }
            Text("وصفاتي", style = MaterialTheme.typography.headlineSmall)
            Text("السعرات من بيانات كل مكوّن المحفوظة، ومش بتتحسب من الماكروز.", fontSize = 12.sp)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إنشاء وصفة", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = recipeName,
                        onValueChange = onNameChange,
                        label = { Text("اسم الوصفة") },
                        modifier = Modifier.fillMaxWidth().testTag("recipe-name")
                    )
                    OutlinedTextField(
                        value = servings,
                        onValueChange = onServingsChange,
                        label = { Text("عدد الحصص الناتجة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("recipe-servings")
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        label = { Text("ابحث عن مكوّن من قاعدة الأكل") },
                        modifier = Modifier.fillMaxWidth().testTag("recipe-food-search")
                    )
                    foods.forEach { food ->
                        TextButton(onClick = { onSelectFood(food) }, modifier = Modifier.fillMaxWidth()) {
                            Text(food.nameAr)
                        }
                    }

                    selectedFoodName?.let { Text("المكوّن المختار: $it", fontSize = 13.sp) }
                    if (selectedFoodName != null) {
                        OutlinedTextField(
                            value = grams,
                            onValueChange = onGramsChange,
                            label = { Text("وزن المكوّن بالجرام") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("recipe-ingredient-grams")
                        )
                        OutlinedButton(onClick = onAddIngredient, modifier = Modifier.fillMaxWidth()) {
                            Text("أضف المكوّن")
                        }
                    }
                    ingredients.forEach { ingredient ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${ingredient.nameSnapshot} · ${ingredient.grams} جم", modifier = Modifier.weight(1f))
                            TextButton(onClick = { onRemoveIngredient(ingredient.foodId) }) { Text("حذف") }
                        }
                    }
                    if (ingredients.isNotEmpty()) {
                        val servingsValue = parseRecipeDecimal(servings)?.takeIf { it.isFinite() && it > 0.0 }
                        if (servingsValue != null) {
                            val draft = Recipe(
                                id = "preview",
                                name = recipeName.ifBlank { "وصفة جديدة" },
                                ingredients = ingredients,
                                servings = servingsValue
                            )
                            Text(
                                "للحصة: ${draft.nutritionPerServing.kcal.toInt()} سعرة · " +
                                    "${draft.nutritionPerServing.proteinG.toInt()} جم بروتين",
                                fontSize = 13.sp
                            )
                        } else {
                            Text("اكتب عدد الحصص لعرض القيم لكل حصة.", fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = onSaveRecipe,
                        enabled = recipeName.isNotBlank() && ingredients.isNotEmpty() &&
                            parseRecipeDecimal(servings)?.let { it.isFinite() && it > 0.0 } == true,
                        modifier = Modifier.fillMaxWidth().testTag("recipe-save")
                    ) { Text("احفظ الوصفة") }
                }
            }
        }
        item {
            Text("الوجبة اللي هتتسجل فيها", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RECIPE_MEALS.forEach { (key, label) ->
                    FilterChip(
                        selected = mealType == key,
                        onClick = { onMealTypeChange(key) },
                        label = { Text(label) }
                    )
                }
            }
        }
        item { Text("الوصفات المحفوظة", style = MaterialTheme.typography.titleMedium) }
        if (loading) item { Text("بنحمّل الوصفات...") }
        if (!loading && recipes.isEmpty()) item { Text("لسه مفيش وصفات. أنشئ أول وصفة من مكونات قاعدة الأكل.") }
        items(recipes, key = RecipeDetailsUi::id) { recipe ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        servingLine(recipe.kcalPerServing, recipe.proteinPerServing),
                        fontSize = 13.sp
                    )
                    Text("المكونات: ${recipe.ingredients.joinToString("، ") { it.name }}", fontSize = 12.sp)
                    OutlinedTextField(
                        value = servingInputs[recipe.id].orEmpty(),
                        onValueChange = { onServingChange(recipe.id, it) },
                        label = { Text("عدد الحصص للتسجيل") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("recipe-log-servings-${recipe.id}")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onLogRecipe(recipe.id, servingInputs[recipe.id].orEmpty()) },
                            enabled = recipe.totalWeightG?.let { it.isFinite() && it > 0.0 } == true &&
                                recipe.kcalPerServing?.isFinite() == true &&
                                recipe.proteinPerServing?.isFinite() == true &&
                                recipe.carbsPerServing?.isFinite() == true &&
                                recipe.fatPerServing?.isFinite() == true &&
                                RECIPE_MEALS.any { it.first == mealType } &&
                                parseRecipeDecimal(servingInputs[recipe.id].orEmpty())
                                    ?.let { it.isFinite() && it > 0.0 } == true,
                            modifier = Modifier.weight(1f)
                        ) { Text("سجل في يومي") }
                        TextButton(onClick = { onDeleteRecipe(recipe.id) }) { Text("حذف") }
                    }
                }
            }
        }
        error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) } }
        message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp) } }
    }
}

/**
 * سطر الحصة في قايمة الوصفات. أرقام غربية زي كل شاشات التطبيق — كان بيطبع مشرقي
 * هنا وبس، والحصة اللي مش محسوبة بتتكتب "غير متاح" مش صفر.
 */
internal fun servingLine(kcalPerServing: Double?, proteinPerServing: Double?): String {
    val kcal = kcalPerServing?.toInt()?.toString() ?: "غير متاح"
    val protein = proteinPerServing?.toInt()?.toString() ?: "غير متاح"
    return "الحصة: $kcal سعرة · $protein جم بروتين"
}
