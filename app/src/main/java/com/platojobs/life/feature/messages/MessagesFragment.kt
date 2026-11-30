package com.platojobs.life.feature.messages

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.platojobs.life.R
import com.platojobs.life.core.di.appContainer
import com.platojobs.life.core.model.Message
import com.platojobs.life.core.model.MessageType
import com.platojobs.life.core.permission.PermissionUtils
import com.platojobs.life.core.ui.BaseFragment
import com.platojobs.life.core.ui.toast
import com.platojobs.life.core.ui.viewModelFactory
import com.platojobs.life.databinding.FragmentMessagesBinding
import com.platojobs.life.feature.orderdetail.OrderDetailActivity
import kotlinx.coroutines.launch

class MessagesFragment : BaseFragment<FragmentMessagesBinding>() {

    private val container by lazy { requireContext().appContainer }

    private val viewModel: MessagesViewModel by viewModels {
        viewModelFactory { MessagesViewModel(container.messageRepository) }
    }

    private lateinit var messageAdapter: MessageAdapter

    private val notificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        updateNotificationCard()
        if (!granted) toast(getString(R.string.notification_permission_denied))
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentMessagesBinding =
        FragmentMessagesBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        messageAdapter = MessageAdapter(::handleMessageClick)
        binding.rvMessages.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = messageAdapter
        }
        binding.emptyState.emptyTitle.setText(R.string.messages_empty)
        binding.btnReadAll.setOnClickListener {
            viewModel.markAllRead()
            toast(getString(R.string.messages_mark_read))
        }
        binding.btnEnableNotify.setOnClickListener { requestNotificationPermission() }
        collectState()
        updateNotificationCard()
    }

    override fun onResume() {
        super.onResume()
        updateNotificationCard()
    }

    private fun collectState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    messageAdapter.submitList(state.messages)
                    binding.emptyState.root.isVisible = state.messages.isEmpty()
                }
            }
        }
    }

    private fun updateNotificationCard() {
        val granted = PermissionUtils.hasNotificationPermission(requireContext())
        binding.cardNotify.isVisible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !granted
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun handleMessageClick(message: Message) {
        viewModel.markRead(message)
        if (message.type == MessageType.ORDER) {
            val orderId = message.id.removePrefix("msg_")
            if (orderId.isNotBlank()) {
                OrderDetailActivity.start(requireContext(), orderId)
            }
        }
    }
}
