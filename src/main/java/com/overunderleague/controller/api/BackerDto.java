package com.overunderleague.controller.api;

import java.util.List;

/**
 * @param value net change to this member's points if this side wins, over all their picks in the game (2 dp)
 * @param picks all of this member's picks in the game
 */
public record BackerDto(String userNickname, double value, List<GamePickDto> picks) {
}
