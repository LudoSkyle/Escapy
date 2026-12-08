package fr.skyle.escapy.domain.exception

/** The title of a game is too short, too long, or has a control character. */
class InvalidGameTitleException(cause: Throwable? = null) : Exception("Invalid game title", cause)

/** The user already runs as many games as they may at once. */
class TooManyGamesException(cause: Throwable? = null) : Exception("Too many games", cause)

/** The user plays a game not finished yet: they join or create no other. */
class AlreadyPlayingException(cause: Throwable? = null) : Exception("Already playing a game", cause)

/** The user runs a game not finished yet: they join no other. */
class AlreadyMasteringException(cause: Throwable? = null) : Exception("Already running a game", cause)

/** The code typed cannot be the code of a game: its length, or a character no code has. */
class InvalidJoinCodeException(cause: Throwable? = null) : Exception("Invalid join code", cause)

/** No game has this code, or the game was deleted. */
class GameNotFoundException(cause: Throwable? = null) : Exception("Game not found", cause)

/** The game no longer waits for players. */
class GameNotJoinableException(cause: Throwable? = null) : Exception("Game not joinable", cause)

/** The game has as many players as its game master allowed. */
class GameFullException(cause: Throwable? = null) : Exception("Game full", cause)

/** The game master excluded the user from this game. */
class ExcludedFromGameException(cause: Throwable? = null) : Exception("Excluded from the game", cause)

/** The action is for the game master of the game only. */
class NotGameMasterException(cause: Throwable? = null) : Exception("Not the game master", cause)

/** The timer of a game that has not started yet: the game master starts it first. */
class GameNotStartedException(cause: Throwable? = null) : Exception("Game not started", cause)

/** The game is over: its timer no longer changes. */
class GameFinishedException(cause: Throwable? = null) : Exception("Game finished", cause)

/** The minutes to add are out of bounds, or would add too much in all. */
class InvalidAddedTimeException(cause: Throwable? = null) : Exception("Invalid added time", cause)

/** The message is empty, or longer than ChatRules.MESSAGE_MAX_LENGTH. */
class InvalidMessageException(cause: Throwable? = null) : Exception("Invalid message", cause)

/** The chat refused the message: the game is over, or the user is no longer a member. */
class MessageRefusedException(cause: Throwable? = null) : Exception("Message refused", cause)

/** The game is paused: answers wait for it to go on. */
class GamePausedException(cause: Throwable? = null) : Exception("Game paused", cause)

/** The mission written breaks a rule of MissionRules. */
class InvalidMissionException(cause: Throwable? = null) : Exception("Invalid mission", cause)

/** No mission the user may see has this id: deleted, or locked for a player. */
class MissionNotFoundException(cause: Throwable? = null) : Exception("Mission not found", cause)

/** The mission has no attempt left: it is closed, and takes no more answers. */
class MissionClosedException(cause: Throwable? = null) : Exception("Mission closed", cause)

/** The game has as many missions as it may. */
class TooManyMissionsException(cause: Throwable? = null) : Exception("Too many missions", cause)

/** Too many answers were sent to this mission this minute, by all the players together. */
class TooManyAnswersException(cause: Throwable? = null) : Exception("Too many answers", cause)

/** No mission the players of this game see has this QR code, or what was scanned is no code of a mission. */
class QrCodeUnknownException(cause: Throwable? = null) : Exception("QR code unknown", cause)

/** The hint written breaks a rule of HintRules. */
class InvalidHintException(cause: Throwable? = null) : Exception("Invalid hint", cause)

/** The image of a hint could not be sent or read, for a reason other than the network. */
class HintImageFailedException(cause: Throwable? = null) : Exception("Hint image failed", cause)

/** No scenario of the user has this id: deleted, expired, or never theirs. */
class ScenarioNotFoundException(cause: Throwable? = null) : Exception("Scenario not found", cause)

/** The scenario written breaks a rule of ScenarioRules. */
class InvalidScenarioException(cause: Throwable? = null) : Exception("Invalid scenario", cause)

/** The user keeps as many scenarios as they may. */
class TooManyScenariosException(cause: Throwable? = null) : Exception("Too many scenarios", cause)

/** No hint of the game is prepared with this id. */
class HintNotFoundException(cause: Throwable? = null) : Exception("Hint not found", cause)

/** The game has as many hints as it may. */
class TooManyHintsException(cause: Throwable? = null) : Exception("Too many hints", cause)

/** The game sent all the hints its game master allowed. */
class HintLimitReachedException(cause: Throwable? = null) : Exception("Hint limit reached", cause)

/** The file is no archive of a scenario the app reads, or what it holds is refused. */
class InvalidScenarioArchiveException(cause: Throwable? = null) : Exception("Invalid scenario archive", cause)

/** The archive was made by a newer version of the app. */
class ScenarioArchiveTooNewException(cause: Throwable? = null) : Exception("Scenario archive too new", cause)
