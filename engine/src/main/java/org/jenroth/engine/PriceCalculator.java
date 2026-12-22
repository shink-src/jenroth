package org.jenroth.engine;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.Condition.CONDITION_DEAD;
import static org.jenroth.engine.objects.Condition.CONDITION_ERADICATED;
import static org.jenroth.engine.objects.Condition.CONDITION_PETRIFIED;

import org.jenroth.engine.data.HouseData;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;

/** Calculates the various prices and deals with them. */
public final class PriceCalculator {
    private PriceCalculator() {}

    /**
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Base item identify price, before applying merchant skill.
     */
    //----- (004B824B) --------------------------------------------------------
    public static int baseItemIdentifyPrice(float priceMultiplier) {
        return Math.max(1, (int) (priceMultiplier * 50));
    }

    /**
     * @param realValue                 Item base value.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Base item repair price, before applying merchant skill.
     */
    //----- (004B8265) --------------------------------------------------------
    public static int baseItemRepairPrice(int realValue, float priceMultiplier) {
        return Math.max(1, (int) (realValue / (6.0f - priceMultiplier)));
    }

    /**
     * @param realValue                 Item base value.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Base item buying price, before applying merchant skill.
     */
    //----- (004B8233) --------------------------------------------------------
    public static int baseItemBuyingPrice(int realValue, float priceMultiplier) {
        return Math.max(1, (int) (realValue * priceMultiplier));
    }

    /**
     * @param realValue                 Item base value.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Base item selling price, before applying merchant skill.
     */
    //----- (004B8213) --------------------------------------------------------
    public static int baseItemSellingPrice(int realValue, float priceMultiplier) {
        return Math.max(1, (int) (realValue / (priceMultiplier + 2.0f)));
    }

    /**
     * @param player                    Character trying to repair the item.
     * @param realValue                 Item base value.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Price that the player has to pay for repairing an item.
     */
    //----- (004B81C3) --------------------------------------------------------
    public static int itemRepairPriceForPlayer(OeCharacter player, int realValue, float priceMultiplier) {
        int baseCost = (int) (realValue / (6.0f - priceMultiplier));
        int actualCost = applyMerchantDiscount(player, baseCost);
        return Math.max(1, Math.max(baseCost / 3, actualCost));
    }

    /**
     * @param player                    Character trying to identify the item.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Price that the player has to pay for identifying an item.
     */
    //----- (004B8179) --------------------------------------------------------
    public static int itemIdentificationPriceForPlayer(OeCharacter player, float priceMultiplier) {
        int baseCost = (int) (priceMultiplier * 50);
        int actualCost = applyMerchantDiscount(player, baseCost);
        return Math.max(1, Math.max(baseCost / 3, actualCost));
    }

    /**
     * @param player                    Character buying the item.
     * @param realValue                 Real item value.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Price that the player has to pay for buying an item.
     */
    //----- (004B8142) --------------------------------------------------------
    public static int itemBuyingPriceForPlayer(OeCharacter player, int realValue, float priceMultiplier) {
        int price = applyMerchantDiscount(player, realValue * priceMultiplier);
        return Math.max(realValue, price);
    }

    /**
     * @param player                    Character selling the item.
     * @param item                      Item being sold.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Price that the player will get for selling an item.
     */
    //----- (004B8102) --------------------------------------------------------
    public static int itemSellingPriceForPlayer(OeCharacter player, Item item, float priceMultiplier) {
        int realValue = item.GetValue();
        int result = (int) ((realValue / (priceMultiplier + 2.0)) + realValue * playerMerchant(player) / 100.0);

        if (realValue != 0) {
            // can't get less than 1 gold or more than item is actually worth
            result = Math.clamp(result, 1, realValue);
        } else {
            // TODO(Nik-RE-dev): blaster price is 0 and we can sell it for 1 gold because of the code below, but this is
            //                   probably not how it should work
            result = 1;
        }

        if (item.flags.has(ItemFlag.ITEM_BROKEN))
            result = 1;

        return result;
    }

    /**
     * @param player                    Character being healed.
     * @param priceMultiplier           General shop price multiplier.
     * @return                          Price that the player has to pay for healing in a temple.
     */
    //----- (004B807C) --------------------------------------------------------
    public static int templeHealingCostForPlayer(OeCharacter player, float priceMultiplier) {
        Condition conditionIdx = player.GetMajorConditionIdx(); // get worst condition
        int conditionTimeMultiplier = 1;
        int baseConditionMultiplier = 1; // condition good unless otherwise, base price for health and mana

        if (conditionIdx.value() >= CONDITION_DEAD.value() && conditionIdx.value() <= CONDITION_ERADICATED.value()) {
            if (conditionIdx.value() <= CONDITION_PETRIFIED.value()) {
                baseConditionMultiplier = 5; // dead or petri
            } else {
                baseConditionMultiplier = 10; // erad
            }

            conditionTimeMultiplier = player.GetConditionDaysPassed(conditionIdx);
        } else if (conditionIdx.value() < CONDITION_DEAD.value()) {
            // get worst afflicted time of any other condition
            for (int i = 0; i <= 13; i++)
                conditionTimeMultiplier =
                        Math.max(conditionTimeMultiplier, player.GetConditionDaysPassed(Condition.of(i)));
        }

        int result = (int) ((double) conditionTimeMultiplier * baseConditionMultiplier * priceMultiplier);

        return Math.clamp(result, 1, 10000);
    }

    /**
     * @param player                    Character to calculate the value for.
     * @return                          Merchant modifier for the character, a number in range (-inf, 100].
     */
    //----- (004911F3) --------------------------------------------------------
    public static int playerMerchant(OeCharacter player) {
        CombinedSkillValue merchantSkill = player.getActualSkillValue(Skill.SKILL_MERCHANT);
        int multiplier = player.GetMultiplierForSkillLevel(Skill.SKILL_MERCHANT, 1, 2, 3, 5);

        if (merchantSkill.mastery() == Mastery.MASTERY_GRANDMASTER) // gm merchant
            return 100;

        int rep = pParty.GetPartyReputation();
        int bonus = multiplier * merchantSkill.level();

        if (bonus == 0) // no skill so trading on rep alone
            return -rep;

        return Math.min(bonus - rep + 7, 100);
    }

    /**
     * @param player                    Character to calculate the discount for.
     * @param goldAmount                Full price before applying the merchant skill.
     * @return                          Price after applying the merchant skill.
     */
    public static int applyMerchantDiscount(OeCharacter player, int goldAmount) {
        return goldAmount * (100 - playerMerchant(player)) / 100;
    }

    /**
     * @param player                    Character to calculate the discount for.
     * @param goldAmount                Full price before applying the merchant skill.
     * @return                          Price after applying the merchant skill.
     */
    public static int applyMerchantDiscount(OeCharacter player, float goldAmount) {
        return (int) (goldAmount * (100 - playerMerchant(player)) / 100);
    }

    /**
     * @param player                    Character to calculate the cost for.
     * @param house                     House in which the player tries to learn a skill.
     * @return                          Skill learning cost for the character.
     */
    public static int skillLearningCostForPlayer(OeCharacter player, HouseData house) {
        boolean isGuild = house.uType.value() >= HouseType.HOUSE_TYPE_FIRE_GUILD.value()
                && house.uType.value() <= HouseType.HOUSE_TYPE_SELF_GUILD.value();
        // guilds use different multiplier for skill learning
        int baseTeachPrice = (int) ((isGuild ? house.fPriceMultiplier : house.flt_24) * 500.0);
        if (house.uType == HouseType.HOUSE_TYPE_MERCENARY_GUILD)
            baseTeachPrice = 250;
        int effectivePrice = applyMerchantDiscount(player, baseTeachPrice);
        return Math.max(baseTeachPrice / 3, effectivePrice);
    }

    /**
     * @param player                    Character to calculate the cost for.
     * @param house                     Stable or boat building in which the player travels.
     * @return                          Transport cost for the character.
     */
    public static int transportCostForPlayer(OeCharacter player, HouseData house) {
        // boats are 2 times pricier than stables
        int basePrice = house.uType == HouseType.HOUSE_TYPE_STABLE ? 25 : 50;

        int price = applyMerchantDiscount(player, basePrice * house.fPriceMultiplier);
        return Math.max(basePrice / 3, price);
    }

    /**
     * @param player                    Character to calculate the cost for.
     * @param house                     Tavern in which the player tries to buy a room.
     * @return                          Tavern room cost for the character.
     */
    public static int tavernRoomCostForPlayer(OeCharacter player, HouseData house) {
        float houseMult = house.fPriceMultiplier;

        int roomPrice = applyMerchantDiscount(player, houseMult * houseMult / 10);
        int minRoomPrice = (int) (((houseMult * houseMult) / 10) / 3);

        roomPrice = Math.max(minRoomPrice, roomPrice);
        return roomPrice <= 0 ? 1 : roomPrice;
    }

    /**
     * @param player                    Character to calculate the cost for.
     * @param house                     Tavern in which the player tries to buy food.
     * @return                          Tavern food cost for the character.
     */
    public static int tavernFoodCostForPlayer(OeCharacter player, HouseData house) {
        float houseMult = house.fPriceMultiplier;

        int foodPrice = applyMerchantDiscount(player, (float) (Math.pow(houseMult, 3) / 100));
        int minFoodPrice = (int) (Math.pow(houseMult, 3) / 300);

        foodPrice = Math.max(minFoodPrice, foodPrice);
        return foodPrice <= 0 ? 1 : foodPrice;
    }

    /**
     * @param player                    Character to calculate the cost for.
     * @param house                     Training hall in which the player tries to train.
     * @return                          Training cost for the character, or zero if it can't train yet.
     */
    public static int trainingCostForPlayer(OeCharacter player, HouseData house) {
        long expForNextLevel = 1000L * player.uLevel * (player.uLevel + 1) / 2;
        if (player.experience < expForNextLevel)
            return 0;

        int playerClassTier = CharacterEnumFunctions.getClassTier(player.classType);
        int baseTrainPrice = (int) (player.uLevel * house.fPriceMultiplier * (double) playerClassTier);
        int trainPrice = applyMerchantDiscount(player, baseTrainPrice);
        return Math.max(baseTrainPrice / 3, trainPrice);
    }
}
