package com.example.myqm;

import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ViewPagerAdapter extends FragmentStateAdapter {

    public ViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new Sy(); // 第一个 Fragment
            case 1:
                return new Lx(); // 第二个 Fragment
            case 2:
                return new Yy(); // 第三个 Fragment
            case 3:
                return new Wd(); // 第四个 Fragment
            default:
                return new Sy(); // 默认返回第一个 Fragment
        }
    }


    @Override
    public int getItemCount() {
        return 4; // Fragment 的数量
    }
}
