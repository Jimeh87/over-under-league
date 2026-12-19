package com.overunderleague.controller.api;

import java.util.List;

/**
 * One team in a game and the league members cheering for it.
 */
public record GameSideDto(String teamNickname, boolean won, List<BackerDto> backers) {
}
