package com.cgens67.innertube.models.comment

import com.cgens67.innertube.models.Button
import com.cgens67.innertube.models.NavigationEndpoint
import com.cgens67.innertube.models.Runs
import com.cgens67.innertube.models.Thumbnails
import kotlinx.serialization.Serializable

@Serializable
data class CommentThreadRenderer(
    val comment: Comment? = null,
    val commentViewModel: CommentViewModelWrapper? = null,
    val replies: Replies? = null,
    val menu: CommentRenderer.ActionMenu? = null,
    val actionMenu: CommentRenderer.ActionMenu? = null,
    val actionButtons: CommentRenderer.ActionButtons? = null,
) {
    @Serializable
    data class CommentViewModelWrapper(
        val commentViewModel: CommentViewModel? = null,
    ) {
        @Serializable
        data class CommentViewModel(
            val commentId: String? = null,
            val commentKey: String? = null,
            val pinnedText: String? = null,
            val menu: CommentRenderer.ActionMenu? = null,
            val actionMenu: CommentRenderer.ActionMenu? = null,
            val actionButtons: CommentRenderer.ActionButtons? = null,
        )
    }

    @Serializable
    data class Comment(
        val commentRenderer: CommentRenderer? = null,
    )

    @Serializable
    data class Replies(
        val commentRepliesRenderer: CommentRepliesRenderer? = null,
    ) {
        @Serializable
        data class CommentRepliesRenderer(
            val contents: List<Content>? = null,
            val viewReplies: Button? = null,
            val hideReplies: Button? = null,
        ) {
            @Serializable
            data class Content(
                val continuationItemRenderer: ContinuationItemRenderer? = null,
            )
        }
    }
}

@Serializable
data class CommentRenderer(
    val authorText: Runs? = null,
    val authorThumbnail: Thumbnails? = null,
    val contentText: Runs? = null,
    val publishedTimeText: Runs? = null,
    val authorEndpoint: NavigationEndpoint? = null,
    val commentId: String? = null,
    val voteCount: Runs? = null,
    val voteStatus: String? = null,
    val replyCount: Int? = null,
    val actionButtons: ActionButtons? = null,
    val isAuthor: Boolean = false,
    val actionMenu: ActionMenu? = null,
    val gifUrl: String? = null,
    val pinnedCommentBadge: PinnedCommentBadge? = null,
    val isPinned: Boolean = false,
    val pinnedText: String? = null,
    val isCreatorHearted: Boolean = false,
    val creatorHeartAvatarUrl: String? = null,
    val creatorHeartTooltip: String? = null,
) {
    @Serializable
    data class PinnedCommentBadge(
        val pinnedCommentBadgeRenderer: PinnedCommentBadgeRenderer? = null,
    ) {
        @Serializable
        data class PinnedCommentBadgeRenderer(
            val label: Runs? = null,
        )
    }
    fun getDeleteActionToken(): String? {
        val menuAction = actionMenu?.getDeleteActionToken()
        if (menuAction != null) return menuAction

        return actionButtons?.commentActionButtonsRenderer?.deleteButton
            ?.buttonRenderer?.serviceEndpoint?.performCommentActionEndpoint?.action
            ?: actionButtons?.commentActionButtonsRenderer?.deleteButton
                ?.buttonRenderer?.command?.performCommentActionEndpoint?.action
    }

    @Serializable
    data class ActionMenu(
        val menuRenderer: MenuRenderer? = null,
    ) {
        fun getDeleteActionToken(): String? {
            val items = menuRenderer?.items.orEmpty()
            return items.mapNotNull { item ->
                val serviceItem = item.menuServiceItemRenderer
                val navItem = item.menuNavigationItemRenderer
                val text = (serviceItem?.text ?: navItem?.text)?.runs?.firstOrNull()?.text?.lowercase().orEmpty()
                val action = serviceItem?.serviceEndpoint?.performCommentActionEndpoint?.action
                    ?: serviceItem?.command?.performCommentActionEndpoint?.action
                    ?: navItem?.serviceEndpoint?.performCommentActionEndpoint?.action
                    ?: navItem?.command?.performCommentActionEndpoint?.action
                if (action != null && text.contains("delete")) {
                    action
                } else {
                    null
                }
            }.firstOrNull()
        }

        @Serializable
        data class MenuRenderer(
            val items: List<Item>? = null,
        ) {
            @Serializable
            data class Item(
                val menuServiceItemRenderer: MenuServiceItemRenderer? = null,
                val menuNavigationItemRenderer: MenuNavigationItemRenderer? = null,
            ) {
                @Serializable
                data class MenuServiceItemRenderer(
                    val text: Runs? = null,
                    val serviceEndpoint: ServiceEndpoint? = null,
                    val command: ServiceEndpoint? = null,
                ) {
                    @Serializable
                    data class ServiceEndpoint(
                        val performCommentActionEndpoint: PerformCommentActionEndpoint? = null,
                    ) {
                        @Serializable
                        data class PerformCommentActionEndpoint(
                            val action: String? = null,
                        )
                    }
                }

                @Serializable
                data class MenuNavigationItemRenderer(
                    val text: Runs? = null,
                    val serviceEndpoint: MenuServiceItemRenderer.ServiceEndpoint? = null,
                    val command: MenuServiceItemRenderer.ServiceEndpoint? = null,
                )
            }
        }
    }

    @Serializable
    data class ActionButtons(
        val commentActionButtonsRenderer: CommentActionButtonsRenderer? = null,
    ) {
        @Serializable
        data class CommentActionButtonsRenderer(
            val replyButton: ReplyButton? = null,
            val deleteButton: DeleteButton? = null,
            val creatorHeart: CreatorHeart? = null,
        ) {
            @Serializable
            data class CreatorHeart(
                val creatorHeartRenderer: CreatorHeartRenderer? = null,
            ) {
                @Serializable
                data class CreatorHeartRenderer(
                    val isHearted: Boolean? = null,
                    val heartedTooltip: String? = null,
                    val creatorThumbnail: Thumbnails? = null,
                )
            }
            @Serializable
            data class DeleteButton(
                val buttonRenderer: ButtonRenderer? = null,
            ) {
                @Serializable
                data class ButtonRenderer(
                    val serviceEndpoint: ServiceEndpoint? = null,
                    val command: ServiceEndpoint? = null,
                ) {
                    @Serializable
                    data class ServiceEndpoint(
                        val performCommentActionEndpoint: PerformCommentActionEndpoint? = null,
                    ) {
                        @Serializable
                        data class PerformCommentActionEndpoint(
                            val action: String? = null,
                        )
                    }
                }
            }

            @Serializable
            data class ReplyButton(
                val buttonRenderer: ButtonRenderer? = null,
            ) {
                @Serializable
                data class ButtonRenderer(
                    val serviceEndpoint: ServiceEndpoint? = null,
                    val command: ServiceEndpoint? = null,
                ) {
                    @Serializable
                    data class ServiceEndpoint(
                        val createCommentReplyEndpoint: CreateCommentReplyEndpoint? = null,
                        val performCommentActionEndpoint: PerformCommentActionEndpoint? = null,
                    ) {
                        @Serializable
                        data class CreateCommentReplyEndpoint(
                            val createReplyParams: String? = null,
                        )

                        @Serializable
                        data class PerformCommentActionEndpoint(
                            val action: String? = null,
                        )
                    }
                }
            }
        }
    }
}

@Serializable
data class ContinuationItemRenderer(
    val trigger: String? = null,
    val continuationEndpoint: ContinuationEndpoint? = null,
    val button: Button? = null,
) {
    @Serializable
    data class ContinuationEndpoint(
        val clickTrackingParams: String? = null,
        val continuationCommand: ContinuationCommand? = null,
    ) {
        @Serializable
        data class ContinuationCommand(
            val token: String? = null,
        )
    }
}

@Serializable
data class CommentResponse(
    val onResponseReceivedEndpoints: List<OnResponseReceivedEndpoint>? = null,
    val frameworkUpdates: FrameworkUpdates? = null,
) {
    @Serializable
    data class OnResponseReceivedEndpoint(
        val reloadContinuationItemsCommand: ReloadContinuationItemsCommand? = null,
        val appendContinuationItemsAction: AppendContinuationItemsAction? = null,
    ) {
        @Serializable
        data class ReloadContinuationItemsCommand(
            val continuationItems: List<ContinuationItem>? = null,
        )

        @Serializable
        data class AppendContinuationItemsAction(
            val continuationItems: List<ContinuationItem>? = null,
        )

        @Serializable
        data class ContinuationItem(
            val commentsHeaderRenderer: CommentsHeaderRenderer? = null,
            val commentThreadRenderer: CommentThreadRenderer? = null,
            val continuationItemRenderer: ContinuationItemRenderer? = null,
            val commentRenderer: CommentRenderer? = null,
            val commentViewModel: CommentThreadRenderer.CommentViewModelWrapper.CommentViewModel? = null,
        )
    }

    @Serializable
    data class CommentsHeaderRenderer(
        val countText: Runs? = null,
        val sortMenu: SortMenu? = null,
    ) {
        @Serializable
        data class SortMenu(
            val sortFilterSubMenuRenderer: SortFilterSubMenuRenderer? = null,
        ) {
            @Serializable
            data class SortFilterSubMenuRenderer(
                val subMenuItems: List<SubMenuItem>? = null,
            ) {
                @Serializable
                data class SubMenuItem(
                    val title: String? = null,
                    val selected: Boolean? = null,
                    val continuation: Continuation? = null,
                    val serviceEndpoint: ServiceEndpoint? = null,
                ) {
                    @Serializable
                    data class Continuation(
                        val reloadContinuationItemsCommand: ReloadContinuationItemsCommand? = null,
                    ) {
                        @Serializable
                        data class ReloadContinuationItemsCommand(
                            val token: String? = null,
                        )
                    }

                    @Serializable
                    data class ServiceEndpoint(
                        val continuationCommand: ContinuationCommand? = null,
                    ) {
                        @Serializable
                        data class ContinuationCommand(
                            val token: String? = null,
                        )
                    }
                }
            }
        }
    }

    @Serializable
    data class FrameworkUpdates(
        val entityBatchUpdate: EntityBatchUpdate? = null,
    ) {
        @Serializable
        data class EntityBatchUpdate(
            val mutations: List<Mutation>? = null,
        ) {
            @Serializable
            data class Mutation(
                val payload: Payload? = null,
            ) {
                @Serializable
                data class Payload(
                    val commentEntityPayload: CommentEntityPayload? = null,
                    val engagementToolbarStateEntityPayload: EngagementToolbarStateEntityPayload? = null,
                    val engagementToolbarSurfaceEntityPayload: EngagementToolbarSurfaceEntityPayload? = null,
                ) {
                    @Serializable
                    data class CommentEntityPayload(
                        val key: String? = null,
                        val properties: Properties? = null,
                        val author: Author? = null,
                        val toolbar: EngagementToolbarSurfaceEntityPayload.Toolbar? = null,
                    ) {
                        @Serializable
                        data class Properties(
                            val commentId: String? = null,
                            val content: Content? = null,
                            val publishedTime: String? = null,
                            val toolbarStateKey: String? = null,
                            val toolbarSurfaceKey: String? = null,
                        ) {
                            @Serializable
                            data class Content(
                                val content: String? = null,
                            )
                        }

                        @Serializable
                        data class Author(
                            val displayName: String? = null,
                            val avatarThumbnailUrl: String? = null,
                            val channelId: String? = null,
                            val isCurrentUser: Boolean? = null,
                        )
                    }

                    @Serializable
                    data class EngagementToolbarStateEntityPayload(
                        val key: String? = null,
                        val likeState: String? = null,
                        val heartState: String? = null,
                    )

                    @Serializable
                    data class EngagementToolbarSurfaceEntityPayload(
                        val key: String? = null,
                        val toolbar: Toolbar? = null,
                    ) {
                        @Serializable
                        data class Toolbar(
                            val likeCountNotliked: String? = null,
                            val likeCountLiked: String? = null,
                            val replyCount: String? = null,
                            val heartActiveTooltip: String? = null,
                            val creatorThumbnailUrl: String? = null,
                        )
                    }
                }
            }
        }
    }
}
